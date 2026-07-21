package com.autorecorder.app.detection

import android.content.Context
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.recorder.PendingRecording
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
    private val recordingRepository: RecordingRepository
) {
    private enum class CallState { IDLE, RINGING, CONNECTED, ENDED }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    private var state = CallState.IDLE
    private var callSource: CallSource? = null

    // ---- Detector entry points -------------------------------------------------

    /** Notification posted / accessibility detected a call screen (VoIP incoming). */
    fun onVoipIncoming(source: CallSource) = scope.launch { mutex.withLock { handleIncoming(source) } }

    /** Notification removed / accessibility navigated away — a FALSE end event. */
    fun onVoipSignalLost(source: CallSource) = scope.launch { mutex.withLock { handleSignalLost(source) } }

    /** PhoneStateReceiver RINGING — informational only (does not start/stop). */
    fun onPhoneRinging() = scope.launch { mutex.withLock { AppLog.d("CallSM", "Phone RINGING (state=$state)") } }

    /** PhoneStateReceiver OFFHOOK — the call is connected/answered. */
    fun onPhoneOffhook() = scope.launch { mutex.withLock { handleOffhook() } }

    /** PhoneStateReceiver IDLE — the ONLY event that ends the call. */
    fun onPhoneIdle() = scope.launch { mutex.withLock { handleIdle() } }

    // ---- Transitions -----------------------------------------------------------

    private suspend fun handleIncoming(source: CallSource) {
        if (!isEligible(source)) return
        if (state == CallState.RINGING || state == CallState.CONNECTED) {
            AppLog.d("CallSM", "Incoming ignored; already handling a call (state=$state)")
            return
        }
        state = CallState.RINGING
        callSource = source
        ActiveCall.source = source
        AppLog.i("CallSM", "CALL_STATE_RINGING (${source.displayName})")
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
                // Native phone call answered with no prior VoIP incoming — start now.
                if (!isEligible(CallSource.PHONE)) return
                state = CallState.CONNECTED
                callSource = CallSource.PHONE
                ActiveCall.source = CallSource.PHONE
                AppLog.i("CallSM", "CALL_STATE_CONNECTED (Phone, direct)")
                recordingRepository.logActivity("CALL_STATE_CONNECTED", "Phone call connected")
                startRecordingFlow(CallSource.PHONE)
            }
        }
    }

    private suspend fun handleIdle() {
        if (state == CallState.IDLE) return
        val ended = callSource
        AppLog.i("CallSM", "CALL_STATE_ENDED (${ended?.displayName})")
        recordingRepository.logActivity("CALL_STATE_ENDED", "${ended?.displayName} ended")
        // Reset the machine and clear any pending re-arm for this call.
        state = CallState.IDLE
        callSource = null
        ActiveCall.source = null
        PendingRecording.clear()
        RecordingService.stopRecording(context)
    }

    // ---- Recording flow (UNCHANGED re-arm behavior) ----------------------------

    /**
     * Starts recording for [source]. If the capture session is armed, records
     * immediately; otherwise stores a pending request and launches the
     * over-lock-screen re-arm flow. This is the existing, working flow — kept
     * intact per requirements.
     */
    private suspend fun startRecordingFlow(source: CallSource) {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        val locked = keyguard.isKeyguardLocked
        if (RecordingService.isArmed) {
            recordingRepository.logActivity("CALL_DETECTED", "Recording ${source.displayName} (locked=$locked, armed)")
            RecordingService.recordNow(context, source)
        } else {
            AppLog.w("Detection", "CALL_DETECTED_NOT_ARMED (${source.displayName}, locked=$locked)")
            recordingRepository.logActivity("CALL_DETECTED_NOT_ARMED", "Detected ${source.displayName} while not armed; launching re-arm")
            PendingRecording.set(source, System.currentTimeMillis())
            AppLog.i("Detection", "LAUNCHING_REARM_ACTIVITY")
            RecordingService.launchRearm(context, source)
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
        return true
    }
}
