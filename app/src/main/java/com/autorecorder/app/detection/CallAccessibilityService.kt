package com.autorecorder.app.detection

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Optional, user-enabled detector that improves reliability for apps whose call
 * notifications are inconsistent. It observes window/state-change events to see
 * when a known calling app's call UI comes to the foreground.
 *
 * Transparency note: this service is strictly opt-in through the system
 * Accessibility settings, and this app uses it only to detect that a call
 * screen is showing — it does not read message content or automate the UI.
 * (Google restricts accessibility use; if you publish this, you must justify
 * this usage or prefer the notification-listener path.)
 */
@AndroidEntryPoint
class CallAccessibilityService : AccessibilityService() {

    @Inject lateinit var coordinator: CallDetectionCoordinator

    private var currentCallPackage: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val source = CallSource.fromPackage(pkg)

        if (source != null && looksLikeCallScreen(event)) {
            if (currentCallPackage != pkg) {
                currentCallPackage = pkg
                AppLog.i("Accessibility", "Call screen detected: ${source.displayName}")
                coordinator.onVoipIncoming(source)
            }
        } else if (currentCallPackage != null && pkg != currentCallPackage) {
            // Navigating away from the call window is a FALSE end signal — the
            // coordinator ignores it. Only PhoneState IDLE ends the call.
            val ended = CallSource.fromPackage(currentCallPackage)
            currentCallPackage = null
            if (ended != null) coordinator.onVoipSignalLost(ended)
        }
    }

    override fun onInterrupt() {
        AppLog.w("Accessibility", "Service interrupted")
    }

    override fun onServiceConnected() {
        AppLog.i("Accessibility", "Accessibility detector connected")
    }

    /**
     * Best-effort check that the current window is a call UI. We look at the
     * event's class/description for call-related hints. This is heuristic by
     * nature and documented as such.
     */
    private fun looksLikeCallScreen(event: AccessibilityEvent): Boolean {
        val className = event.className?.toString()?.lowercase() ?: ""
        val descriptors = listOf("call", "voip", "video", "voice")
        return descriptors.any { className.contains(it) } || event.text.any { text ->
            descriptors.any { text.toString().lowercase().contains(it) }
        }
    }
}
