package com.autorecorder.app.detection

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import com.autorecorder.app.recorder.ScreenRecorder
import com.autorecorder.app.util.AppLog

/**
 * DIAGNOSTIC ONLY — does not change any behavior.
 *
 * Logs the system screen/lock lifecycle so the exact ordering of screen-off,
 * screen-on, and user-present can be correlated against MediaProjection's
 * onStop(). Each line carries a raw System.currentTimeMillis() timestamp plus
 * the interactive / keyguard state at that instant.
 *
 * These three actions are protected system broadcasts that must be registered
 * at RUNTIME (they cannot be declared in the manifest), so this receiver is
 * registered/unregistered by RecordingService while a session is alive.
 */
class ScreenStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val now = System.currentTimeMillis()
        val action = intent.action ?: return
        val interactive = runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive
        }.getOrDefault(true)
        val locked = runCatching {
            (context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
        }.getOrDefault(false)

        val label = when (action) {
            Intent.ACTION_SCREEN_OFF -> "ACTION_SCREEN_OFF"
            Intent.ACTION_SCREEN_ON -> "ACTION_SCREEN_ON"
            Intent.ACTION_USER_PRESENT -> "ACTION_USER_PRESENT"
            else -> action
        }
        AppLog.w("ScreenState", "$now  $label  interactive=$interactive keyguardLocked=$locked")

        // EXPERIMENT ONLY — detach the display surface the instant the screen goes
        // off, and reattach when it comes back on. Tests whether the projection is
        // revoked because of active frame production or regardless of the surface.
        when (action) {
            Intent.ACTION_SCREEN_OFF -> ScreenRecorder.current?.detachSurfaceForExperiment()
            Intent.ACTION_SCREEN_ON -> ScreenRecorder.current?.reattachSurfaceForExperiment()
        }
    }

    companion object {
        fun filter(): IntentFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
    }
}
