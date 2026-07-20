package com.autorecorder.app.ui.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autorecorder.app.security.LockGate
import com.autorecorder.app.security.SecurityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LockUiState(
    val pinLength: Int = 0,
    val error: Boolean = false,
    val checking: Boolean = false
)

@HiltViewModel
class LockViewModel @Inject constructor(
    private val securityRepository: SecurityRepository
) : ViewModel() {

    private var pin = ""
    private val _state = MutableStateFlow(LockUiState())
    val state: StateFlow<LockUiState> = _state

    val maxLength = SecurityRepository.PIN_LENGTH

    fun onDigit(digit: Char) {
        if (_state.value.checking) return
        if (pin.length >= maxLength) return
        pin += digit
        _state.value = LockUiState(pinLength = pin.length, error = false)
        if (pin.length == maxLength) verify()
    }

    fun onBackspace() {
        if (_state.value.checking || pin.isEmpty()) return
        pin = pin.dropLast(1)
        _state.value = _state.value.copy(pinLength = pin.length, error = false)
    }

    private fun verify() {
        _state.value = _state.value.copy(checking = true)
        viewModelScope.launch {
            val ok = securityRepository.verifyPin(pin)
            pin = ""
            if (ok) {
                LockGate.unlock()
                _state.value = LockUiState()
            } else {
                _state.value = LockUiState(error = true)
            }
        }
    }
}
