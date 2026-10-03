package com.autorecorder.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.RecordingResolution
import com.autorecorder.app.repository.AppSettings
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.repository.ThemeMode
import com.autorecorder.app.recorder.ProjectionRequestActivity
import com.autorecorder.app.security.LockGate
import com.autorecorder.app.security.SecurityRepository
import com.autorecorder.app.helper.AudioHelperClient
import com.autorecorder.app.helper.HelperPingResult
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog
import com.autorecorder.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import android.content.Context
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val securityRepository: SecurityRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings()
    )

    val lockEnabled: StateFlow<Boolean> = securityRepository.isLockEnabled.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), false
    )

    val reLockOnBackground: StateFlow<Boolean> = securityRepository.reLockOnBackground.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), false
    )

    private val _helperPing = MutableStateFlow<HelperPingResult?>(null)
    val helperPing: StateFlow<HelperPingResult?> = _helperPing

    init {
        if (!BuildConfig.IS_HELPER_APP) {
            refreshHelperStatus()
        }
    }

    /** Set a new PIN and enable the lock. Keeps the app unlocked for this session. */
    fun setPin(pin: String) = launch {
        securityRepository.setPin(pin)
        // The user just authenticated by choosing the PIN — don't lock them out now.
        LockGate.unlock()
    }

    /** Verify current PIN then replace it. Result delivered via [onResult]. */
    fun changePin(current: String, new: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(securityRepository.changePin(current, new)) }
    }

    /** Verify current PIN then disable the lock. Result delivered via [onResult]. */
    fun disableLock(current: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (securityRepository.verifyPin(current)) {
                securityRepository.disableLock()
                onResult(true)
            } else onResult(false)
        }
    }

    fun setReLockOnBackground(enabled: Boolean) = launch {
        securityRepository.setReLockOnBackground(enabled)
    }

    fun setAutoRecord(enabled: Boolean) = launch {
        settingsRepository.setAutoRecord(enabled)
        if (enabled) {
            if (!RecordingService.isArmed) {
                ProjectionRequestActivity.request(context, ProjectionRequestActivity.PURPOSE_ARM)
            }
        } else {
            RecordingService.disarm(context)
        }
    }
    fun setRecordMic(enabled: Boolean) = launch { settingsRepository.setRecordMic(enabled) }
    fun setUseVoipAudioHelper(enabled: Boolean) = launch { settingsRepository.setUseVoipAudioHelper(enabled) }
    fun setHelperPassiveWhenMainInstalled(enabled: Boolean) =
        launch { settingsRepository.setHelperPassiveWhenMainInstalled(enabled) }

    fun refreshHelperStatus() = launch {
        _helperPing.value = AudioHelperClient.pingHelper(context)
    }
    fun setSourceEnabled(source: CallSource, enabled: Boolean) =
        launch { settingsRepository.setSourceEnabled(source, enabled) }

    fun setEnabledSources(sources: Set<CallSource>) =
        launch { settingsRepository.setEnabledSources(sources) }

    fun selectAllSources() =
        launch { settingsRepository.setEnabledSources(CallSource.toggleable.toSet()) }

    fun clearAllSources() = launch { settingsRepository.setEnabledSources(emptySet()) }

    fun selectMessagingPreset() =
        launch { settingsRepository.setEnabledSources(CallSource.messagingPreset) }
    fun setResolution(resolution: RecordingResolution) =
        launch { settingsRepository.setResolution(resolution) }
    fun setBitrate(bitrate: Int) = launch { settingsRepository.setBitrate(bitrate) }
    fun setMaxStorage(mb: Int) = launch { settingsRepository.setMaxStorage(mb) }
    fun setDeleteOld(enabled: Boolean) = launch { settingsRepository.setDeleteOld(enabled) }
    fun setDarkMode(mode: ThemeMode) = launch { settingsRepository.setDarkMode(mode) }
    fun setDynamicColor(enabled: Boolean) = launch { settingsRepository.setDynamicColor(enabled) }

    fun exportLogs(): String = AppLog.exportText()

    private inline fun launch(crossinline block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
