package com.autorecorder.app.detection

import android.content.Context
import com.autorecorder.app.model.CallSource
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
            if (activeCallSource != null) {
                AppLog.d("Detection", "Already handling a call; ignoring duplicate")
                return@launch
            }

            if (!RecordingService.isArmed) {
                // Auto-record is on but the capture session isn't armed (e.g. the
                // service was killed by battery optimization, or consent was never
                // granted). We cannot pop the consent dialog from the background.
                AppLog.w("Detection", "Auto-record on but session NOT armed; cannot start silently")
                recordingRepository.logActivity(
                    "NOT_ARMED",
                    "Detected ${source.displayName} call but capture session was not armed. Re-open the app / re-enable auto-record."
                )
                return@launch
            }

            activeCallSource = source
            recordingRepository.logActivity("CALL_DETECTED", "Detected ${source.displayName} call")
            RecordingService.recordNow(context, source)
        }
    }

    fun onCallEnded(source: CallSource) {
        scope.launch {
            if (activeCallSource == null) return@launch
            AppLog.i("Detection", "Call ended (${source.displayName}); stopping recording")
            recordingRepository.logActivity("CALL_ENDED", "${source.displayName} call ended")
            RecordingService.stopRecording(context)
            activeCallSource = null
        }
    }
}
