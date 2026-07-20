package com.autorecorder.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.RecordingState
import com.autorecorder.app.recorder.ProjectionRequestActivity
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.MediaUtils
import com.autorecorder.app.util.PermissionUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class HomeUiState(
    val todayCount: Int = 0,
    val storageUsed: String = "0 B",
    val recordingState: RecordingState = RecordingState.Idle,
    val autoRecordEnabled: Boolean = false,
    val permissionsReady: Boolean = false,
    val armed: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    application: Application,
    private val repository: RecordingRepository,
    private val settingsRepository: SettingsRepository
) : AndroidViewModel(application) {

    private val startOfToday: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val permissionsReady = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeRecordingsSince(startOfToday),
        repository.observeTotalSize(),
        RecordingService.state,
        settingsRepository.settings,
        // Combine the two boolean flows into one so we stay within combine's arity.
        combine(permissionsReady, RecordingService.armedState) { perms, armed -> perms to armed }
    ) { today, totalSize, recState, settings, permsAndArmed ->
        HomeUiState(
            todayCount = today.size,
            storageUsed = MediaUtils.formatSize(totalSize),
            recordingState = recState,
            autoRecordEnabled = settings.autoRecordEnabled,
            permissionsReady = permsAndArmed.first,
            armed = permsAndArmed.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        permissionsReady.value = PermissionUtils.hasMicrophone(ctx) &&
            PermissionUtils.hasNotificationPermission(ctx)
    }

    /**
     * Enabling auto-record arms a persistent capture session (one foreground
     * consent), so calls can be recorded without a dialog. Disabling tears it
     * down. Consent must be requested here because Android only allows it from
     * the foreground — which is exactly where this toggle runs.
     */
    fun toggleAutoRecord(enabled: Boolean) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            settingsRepository.setAutoRecord(enabled)
            if (enabled) {
                if (!RecordingService.isArmed) {
                    ProjectionRequestActivity.request(ctx, ProjectionRequestActivity.PURPOSE_ARM)
                }
            } else {
                RecordingService.disarm(ctx)
            }
        }
    }

    /**
     * Explicitly arm the capture session (requests the one-time consent). Used
     * when auto-record is already on but the session isn't armed — e.g. after
     * the app restarted or the service was killed by battery management.
     */
    fun armNow() {
        val ctx = getApplication<Application>()
        if (!RecordingService.isArmed) {
            ProjectionRequestActivity.request(ctx, ProjectionRequestActivity.PURPOSE_ARM)
        }
    }

    /** Manual quick-record. Reuses the armed session if present, else one-shot. */
    fun quickRecordToggle() {
        val ctx = getApplication<Application>()
        when (RecordingService.state.value) {
            is RecordingState.Recording -> RecordingService.stopRecording(ctx)
            else -> if (RecordingService.isArmed) {
                RecordingService.recordNow(ctx, CallSource.MANUAL)
            } else {
                ProjectionRequestActivity.request(ctx, ProjectionRequestActivity.PURPOSE_ONESHOT)
            }
        }
    }
}
