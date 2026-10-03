package com.autorecorder.app.detection

import android.content.Context
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.isVoipApp
import com.autorecorder.app.recorder.PendingRecording
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.helper.DelegatedRecordingSession
import com.autorecorder.app.helper.VoipHelperPolicy
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Call state machine. Different detectors fire different, unreliable signals:
 *  - Notification posted / accessibility "call screen" -> the call is RINGING.
 *  - Notification removed / accessibility "away" -> FALSE end events; these fire
 *    mid-call (e.g. the call UI redraws) and must NOT stop recording.
 *  - PhoneStateReceiver OFFHOOK -> the call is CONNECTED (answered).
 *  - PhoneStateReceiver IDLE -> the call has truly ENDED; the ONLY signal that
 *    stops recording.
 *
 * States: IDLE -> RINGING -> CONNECTED -> ENDED (-> IDLE). This guarantees
 * exactly one recording per call: it starts once (RINGING for VoIP, or OFFHOOK
 * for a native call) and stops once (IDLE).
 *
 * All transitions are serialized with a Mutex so concurrent detector callbacks
 * cannot race.
 */
@Singleton
class CallDetectionCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val recordingRepository: RecordingRepository,
    private val contactResolver: ContactResolver
) {
    private enum class CallState { IDLE, RINGING, CONNECTED, ENDED }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    private var state = CallState.IDLE
    private var callSource: CallSource? = null
    /** True between OFFHOOK (phone) and deferred record start — VoIP may still arrive. */
    private var awaitingVoipAfterOffhook = false
    private var deferredPhoneRecording: Job? = null
    /** End delegated VoIP after call notification disappears (telephony IDLE can lag). */
    private var delegatedEndAfterSignalLost: Job? = null

    /** Samsung often reports PHONE OFFHOOK before WhatsApp posts its notification. */
    private companion object {
        const val VOIP_OVER_PHONE_DEFER_MS = 3_200L
        const val DELEGATED_END_AFTER_NOTIFICATION_REMOVED_MS = 2_500L
    }

    // ---- Detector entry points -------------------------------------------------

    /**
     * Notification posted / accessibility detected a call screen (VoIP incoming).
     * [callerName] is the best-effort name pulled from the notification title.
     */
    fun onVoipIncoming(source: CallSource, callerName: String? = null) =
        scope.launch { mutex.withLock { handleIncoming(source, callerName) } }

    /** Accessibility navigated away from call UI — usually a FALSE end event. */
    fun onVoipSignalLost(source: CallSource) = scope.launch { mutex.withLock { handleSignalLost(source) } }

    /** Ongoing-call notification removed — may end helper-delegated capture (debounced). */
    fun onVoipNotificationRemoved(source: CallSource) =
        scope.launch { mutex.withLock { handleNotificationRemoved(source) } }

    /** PhoneStateReceiver RINGING — informational only (does not start/stop). */
    fun onPhoneRinging() = scope.launch { mutex.withLock { AppLog.d("CallSM", "Phone RINGING (state=$state)") } }

    /** PhoneStateReceiver OFFHOOK — the call is connected/answered. */
    fun onPhoneOffhook() = scope.launch { mutex.withLock { handleOffhook() } }

    /** PhoneStateReceiver IDLE — the ONLY event that ends the call. */
    fun onPhoneIdle() = scope.launch { mutex.withLock { handleIdle() } }

    // ---- Transitions -----------------------------------------------------------

    private suspend fun handleIncoming(source: CallSource, callerName: String?) {
        if (!isEligible(source)) return

        // Telephony OFFHOOK can arrive before the VoIP notification (common on Samsung).
        if (source.isVoipApp && callSource == CallSource.PHONE &&
            (state == CallState.CONNECTED || state == CallState.RINGING || awaitingVoipAfterOffhook)
        ) {
            if (takeVoipOverPhoneTelephony(source, callerName)) return
        }

        cancelDelegatedEndAfterSignalLost()
        if (state == CallState.RINGING || state == CallState.CONNECTED) {
            if (callSource == source) {
                AppLog.d("CallSM", "Incoming ignored; already on ${source.displayName}")
            } else {
                AppLog.d("CallSM", "Incoming ignored; already handling a call (state=$state)")
            }
            return
        }
        state = CallState.RINGING
        callSource = source
        ActiveCall.begin(source, callerName)
        AppLog.i("CallSM", "CALL_STATE_RINGING (${source.displayName}${callerName?.let { " · $it" } ?: ""})")
        recordingRepository.logActivity("CALL_STATE_RINGING", "${source.displayName} ringing")
        startRecordingFlow(source)
    }

    private fun handleSignalLost(source: CallSource) {
        if (state == CallState.RINGING || state == CallState.CONNECTED) {
            // A call is in progress — ignore. Only PhoneState IDLE ends a call.
            AppLog.w("CallSM", "IGNORE_FALSE_END_EVENT (signal lost from ${source.displayName}, state=$state)")
        } else {
            AppLog.d("CallSM", "Signal lost ignored (no active call, state=$state)")
        }
    }

    private fun handleNotificationRemoved(source: CallSource) {
        if (state == CallState.RINGING || state == CallState.CONNECTED) {
            if (
                !BuildConfig.IS_HELPER_APP &&
                DelegatedRecordingSession.active &&
                callSource == source
            ) {
                scheduleDelegatedEndAfterNotificationRemoved(source)
                return
            }
            AppLog.w("CallSM", "IGNORE_FALSE_END_EVENT (notification removed ${source.displayName}, state=$state)")
        } else {
            AppLog.d("CallSM", "Notification removed ignored (no active call, state=$state)")
        }
    }

    private fun scheduleDelegatedEndAfterNotificationRemoved(source: CallSource) {
        delegatedEndAfterSignalLost?.cancel()
        delegatedEndAfterSignalLost = scope.launch {
            delay(DELEGATED_END_AFTER_NOTIFICATION_REMOVED_MS)
            mutex.withLock {
                delegatedEndAfterSignalLost = null
                if (state != CallState.CONNECTED && state != CallState.RINGING) return@withLock
                if (callSource != source) return@withLock
                if (!DelegatedRecordingSession.active) return@withLock
                AppLog.i("CallSM", "CALL_STATE_ENDED (${source.displayName}, delegated notification removed)")
                handleIdle()
            }
        }
    }

    private fun cancelDelegatedEndAfterSignalLost() {
        delegatedEndAfterSignalLost?.cancel()
        delegatedEndAfterSignalLost = null
    }

    private suspend fun handleOffhook() {
        when (state) {
            CallState.RINGING -> {
                // VoIP call answered — recording already started at RINGING; do NOT restart.
                state = CallState.CONNECTED
                AppLog.i("CallSM", "CALL_STATE_CONNECTED (${callSource?.displayName})")
                recordingRepository.logActivity("CALL_STATE_CONNECTED", "${callSource?.displayName} connected")
            }
            CallState.CONNECTED -> {
                AppLog.d("CallSM", "OFFHOOK ignored; already connected")
            }
            CallState.IDLE, CallState.ENDED -> {
                if (!isEligible(CallSource.PHONE)) return
                cancelDeferredPhoneRecording()
                state = CallState.CONNECTED
                callSource = CallSource.PHONE
                ActiveCall.begin(CallSource.PHONE, null)
                awaitingVoipAfterOffhook = true
                AppLog.i(
                    "CallSM",
                    "CALL_STATE_CONNECTED (Phone, direct) — deferring record ${VOIP_OVER_PHONE_DEFER_MS}ms for VoIP race"
                )
                recordingRepository.logActivity("CALL_STATE_CONNECTED", "Phone OFFHOOK; waiting for VoIP signal")
                deferredPhoneRecording = scope.launch {
                    delay(VOIP_OVER_PHONE_DEFER_MS)
                    mutex.withLock {
                        deferredPhoneRecording = null
                        if (!awaitingVoipAfterOffhook) return@withLock
                        if (state != CallState.CONNECTED || callSource != CallSource.PHONE) return@withLock
                        awaitingVoipAfterOffhook = false
                        AppLog.i("CallSM", "Deferred phone record start (no VoIP notification)")
                        startRecordingFlow(CallSource.PHONE)
                    }
                }
            }
        }
    }

    private suspend fun handleIdle() {
        cancelDeferredPhoneRecording()
        cancelDelegatedEndAfterSignalLost()
        awaitingVoipAfterOffhook = false
        if (state == CallState.IDLE) return
        val ended = callSource
        AppLog.i("CallSM", "CALL_STATE_ENDED (${ended?.displayName})")
        recordingRepository.logActivity("CALL_STATE_ENDED", "${ended?.displayName} ended")

        // For native phone calls the call-log row (number, direction, cached name)
        // only exists once the call ends — resolve it now so the saved recording
        // shows a contact instead of a raw file name. VoIP calls keep the caller
        // name captured from the notification at RINGING.
        if (ended == CallSource.PHONE && !ActiveCall.voipSignalSeen) {
            runCatching { contactResolver.resolveLatestNativeCall() }
        }

        // Reset the machine. ActiveCall.end() keeps the resolved metadata so the
        // asynchronous finalize in RecordingService can still label the file.
        state = CallState.IDLE
        callSource = null
        PendingRecording.clear()
        RecordingService.stopRecording(context)
        ActiveCall.end()
    }

    // ---- Recording flow --------------------------------------------------------

    /**
     * Starts recording for [source].
     *  - If the capture session is armed, record video immediately (reusing the
     *    live projection — no consent dialog).
     *  - If NOT armed (projection unavailable, e.g. the screen is locked), start a
     *    mic-only audio recording instead so the call is never lost. This is the
     *    automatic video → audio fallback: no user interaction required.
     */
    private fun cancelDeferredPhoneRecording() {
        deferredPhoneRecording?.cancel()
        deferredPhoneRecording = null
    }

    /**
     * VoIP notification arrived while telephony still looks like a phone call.
     * Cancel the deferred phone start and drop any mistaken screen/mic capture.
     */
    private suspend fun takeVoipOverPhoneTelephony(source: CallSource, callerName: String?): Boolean {
        cancelDeferredPhoneRecording()
        awaitingVoipAfterOffhook = false
        callSource = source
        ActiveCall.begin(source, callerName)
        val label = "${source.displayName}${callerName?.let { " · $it" } ?: ""}"
        AppLog.i("CallSM", "VoIP took over phone telephony ($label)")
        recordingRepository.logActivity("CALL_VOIP_OVER_PHONE", label)
        RecordingService.discardMisclassifiedPhoneCapture(context)
        startRecordingFlow(source)
        return true
    }

    private suspend fun startRecordingFlow(source: CallSource) {
        awaitingVoipAfterOffhook = false
        cancelDeferredPhoneRecording()
        if (BuildConfig.IS_HELPER_APP && source == CallSource.PHONE) {
            AppLog.d("CallSM", "Phone call ignored on Audio Helper")
            return
        }
        val settings = settingsRepository.settings.first()
        if (VoipHelperPolicy.shouldDelegateVoipToHelper(context, settings, source)) {
            recordingRepository.logActivity(
                "HELPER_START",
                if (RecordingService.isArmed) {
                    "Delegating ${source.displayName} audio to Helper + screen on main"
                } else {
                    "Delegating ${source.displayName} to Audio Helper (audio only; not armed)"
                }
            )
            if (RecordingService.startDelegatedVoip(context, source)) {
                return
            }
            AppLog.w("CallSM", "Helper delegate failed; falling back to local recording path")
            recordingRepository.logActivity("HELPER_START_FAILED", "Audio Helper unavailable; using local path")
        }
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        val locked = keyguard.isKeyguardLocked
        if (RecordingService.isArmed) {
            recordingRepository.logActivity("CALL_DETECTED", "Recording ${source.displayName} (locked=$locked, armed)")
            RecordingService.recordNow(context, source)
        } else {
            AppLog.w("Detection", "CALL_DETECTED_NOT_ARMED (${source.displayName}, locked=$locked) → audio fallback")
            recordingRepository.logActivity(
                "CALL_DETECTED_NOT_ARMED",
                "Detected ${source.displayName} while not armed; recording audio so the call isn't lost"
            )
            RecordingService.recordAudioFallback(context, source)
        }
    }

    private suspend fun isEligible(source: CallSource): Boolean {
        val settings = settingsRepository.settings.first()
        if (!settings.autoRecordEnabled) {
            AppLog.d("CallSM", "Call (${source.displayName}) ignored; auto-record off")
            return false
        }
        if (source !in settings.enabledSources) {
            AppLog.d("CallSM", "Source ${source.displayName} not enabled for auto-record")
            return false
        }
        if (VoipHelperPolicy.shouldSkipLocalVoipAutoRecord(context, settings, source)) {
            AppLog.d("CallSM", "VoIP (${source.displayName}) skipped locally; main app orchestrates helper")
            return false
        }
        return true
    }
}
