package com.autorecorder.app.ui.helper

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.helper.AudioHelperClient
import com.autorecorder.app.model.RecordingState
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.PermissionUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HelperCompanionUiState(
    val mainAppInstalled: Boolean = false,
    val passiveWhenMainInstalled: Boolean = true,
    val standaloneAutoRecord: Boolean = false,
    val recordingState: RecordingState = RecordingState.Idle,
    val micGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val readyForLinkedUse: Boolean = false
)

@HiltViewModel
class HelperCompanionViewModel @Inject constructor(
    application: Application,
    private val settingsRepository: SettingsRepository
) : AndroidViewModel(application) {

    private val permissionSnapshot = MutableStateFlow(PermissionSnapshot())

    val uiState: StateFlow<HelperCompanionUiState> = combine(
        settingsRepository.settings,
        RecordingService.state,
        permissionSnapshot
    ) { settings, recState, perms ->
        val mainInstalled = AudioHelperClient.isMainAppInstalled(getApplication())
        val linkedReady = mainInstalled &&
            settings.helperPassiveWhenMainInstalled &&
            perms.mic &&
            perms.notificationListener
        HelperCompanionUiState(
            mainAppInstalled = mainInstalled,
            passiveWhenMainInstalled = settings.helperPassiveWhenMainInstalled,
            standaloneAutoRecord = settings.autoRecordEnabled && !settings.helperPassiveWhenMainInstalled,
            recordingState = recState,
            micGranted = perms.mic,
            notificationsGranted = perms.notifications,
            notificationListenerGranted = perms.notificationListener,
            readyForLinkedUse = linkedReady
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HelperCompanionUiState())

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        permissionSnapshot.value = PermissionSnapshot(
            mic = PermissionUtils.hasMicrophone(ctx),
            notifications = PermissionUtils.hasNotificationPermission(ctx),
            notificationListener = PermissionUtils.hasNotificationListenerAccess(ctx)
        )
    }

    fun setPassiveWhenMainInstalled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setHelperPassiveWhenMainInstalled(enabled)
        if (enabled) {
            settingsRepository.setAutoRecord(false)
        }
    }

    fun setStandaloneAutoRecord(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setHelperPassiveWhenMainInstalled(!enabled)
        settingsRepository.setAutoRecord(enabled)
        if (enabled) {
            settingsRepository.setEnabledSources(com.autorecorder.app.model.CallSource.messagingPreset)
        } else {
            RecordingService.disarm(getApplication())
        }
    }

    fun openMainApp(): Boolean {
        val ctx = getApplication<Application>()
        val launch = ctx.packageManager.getLaunchIntentForPackage(AudioHelperClient.mainPackage())
            ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launch)
        return true
    }

    private data class PermissionSnapshot(
        val mic: Boolean = false,
        val notifications: Boolean = false,
        val notificationListener: Boolean = false
    )
}
