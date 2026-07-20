package com.autorecorder.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.repository.AppSettings
import com.autorecorder.app.repository.SettingsRepository
import com.autorecorder.app.security.LockGate
import com.autorecorder.app.security.SecurityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    securityRepository: SecurityRepository
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    /**
     * Tri-state so we can show nothing until the lock setting has actually
     * resolved from disk — avoids briefly flashing either the content (for PIN
     * users) or the lock screen (for users without a PIN).
     */
    val lockState: StateFlow<LockGateState> = combine(
        securityRepository.isLockEnabled,
        LockGate.locked
    ) { enabled, locked ->
        when {
            !enabled -> LockGateState.UNLOCKED
            locked -> LockGateState.LOCKED
            else -> LockGateState.UNLOCKED
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LockGateState.LOADING)
}

enum class LockGateState { LOADING, LOCKED, UNLOCKED }
