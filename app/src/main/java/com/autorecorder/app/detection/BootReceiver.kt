package com.autorecorder.app.detection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autorecorder.app.repository.RecordingRepository
import com.autorecorder.app.util.AppLog
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * After a reboot, the manifest-registered detectors (phone-state receiver,
 * notification listener, accessibility service) are re-bound automatically by
 * the system when their permissions remain granted. There is nothing to
 * silently launch here — we only log that the device booted so the user's
 * activity history is complete.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: RecordingRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        AppLog.i("BootReceiver", "Device booted; detectors will re-bind via the system")
        val pending = goAsync()
        Thread {
            try {
                kotlinx.coroutines.runBlocking {
                    repository.logActivity("BOOT", "Device rebooted")
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
