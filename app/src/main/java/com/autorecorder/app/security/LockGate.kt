package com.autorecorder.app.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Process-wide holder for the "is the app currently locked" state.
 *
 * A singleton (not a ViewModel) so the state survives activity recreation and
 * is shared with the process-lifecycle observer. Starts locked; if no PIN is
 * set, the UI simply ignores it (the gate is `lockEnabled && locked`).
 */
object LockGate {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked

    /** Whether returning from background should re-lock (mirrors the setting). */
    @Volatile var reLockOnBackground: Boolean = false

    /**
     * Set when the app intentionally shows a system screen (the MediaProjection
     * consent dialog, a settings page) so returning from it doesn't re-lock.
     */
    @Volatile var suppressNextReLock: Boolean = false

    fun lock() { _locked.value = true }
    fun unlock() { _locked.value = false }

    /** Called by the process-lifecycle observer when the app goes to background. */
    fun onAppBackgrounded() {
        if (suppressNextReLock) {
            suppressNextReLock = false
            return
        }
        if (reLockOnBackground) _locked.value = true
    }
}
