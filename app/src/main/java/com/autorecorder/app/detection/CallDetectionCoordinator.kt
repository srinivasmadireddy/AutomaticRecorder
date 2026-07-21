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
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Turns a detected call into a recording action.
 *
 * The "should we record?" decision lives here: auto-record must be enabled AND
 * the specific source toggled on. Recording uses the already-armed screen-
 * capture session (armed in the foreground when the user enabled auto-record),
 * so no consent dialog is needed at call time.
 */
@Singleton
class CallDetectionCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val recordingRepository: RecordingRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var activeCallSource: CallSource? = null

    fun onCallStarted(source: CallSource) {
        scope.launch {
            val settings = settingsRepository.settings.first()
            if (!settings.autoRecordEnabled) {
                AppLog.d("Detection", "Call detected (${source.displayName}) but auto-record is off")
                return@launch
            }
            if (source !in settings.enabledSources) {
                AppLog.d("Detection", "Source ${source.displayName} not enabled for auto-record")
                return@launch
            }
            // Dedupe: one active call at a time. This single guard also prevents
            // duplicate incoming notifications from launching multiple re-arm
            // activities, because activeCallSource is set the first time through.
            if (activeCallSource != null) {
                AppLog.d("Detection", "Already handling a call; ignoring duplicate")
                return@launch
            }

            activeCallSource = source
            ActiveCall.source = source
            val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            val locked = keyguard.isKeyguardLocked

            if (RecordingService.isArmed) {
                recordingRepository.logActivity("CALL_DETECTED", "Detected ${source.displayName} call (locked=$locked, armed)")
                RecordingService.recordNow(context, source)
                return@launch
            }

            // Not armed — the projection was revoked (e.g. after the device was
            // locked). Instead of giving up, remember the request and launch the
            // over-lock-screen re-arm flow so the user's only action is tapping
            // Android's own "Start now" button.
            AppLog.w("Detection", "CALL_DETECTED_NOT_ARMED (${source.displayName}, locked=$locked)")
            recordingRepository.logActivity("CALL_DETECTED_NOT_ARMED", "Detected ${source.displayName} while not armed; launching re-arm")
            PendingRecording.set(source, System.currentTimeMillis())
            AppLog.i("Detection", "LAUNCHING_REARM_ACTIVITY")
            RecordingService.launchRearm(context, source)
        }
    }

    fun onCallEnded(source: CallSource) {
        scope.launch {
            if (activeCallSource == null) return@launch
            ActiveCall.source = null
            AppLog.i("Detection", "Call ended (${source.displayName}); stopping recording")
            recordingRepository.logActivity("CALL_ENDED", "${source.displayName} call ended")
            RecordingService.stopRecording(context)
            activeCallSource = null
        }
    }
}
