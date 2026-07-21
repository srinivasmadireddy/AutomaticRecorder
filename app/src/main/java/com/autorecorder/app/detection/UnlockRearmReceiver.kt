package com.autorecorder.app.detection

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.autorecorder.app.AutoRecorderApp
import com.autorecorder.app.R
import com.autorecorder.app.recorder.ProjectionRequestActivity
import com.autorecorder.app.recorder.RearmPolicy
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog
import com.autorecorder.app.util.PermissionUtils

/**
 * When the device is unlocked (ACTION_USER_PRESENT), if auto-record is enabled
 * but the capture session is NOT armed (it was revoked at lock), prompt the user
 * to re-arm with a single tap.
 *
 * Not a silent re-arm: Android's screen-capture consent is single-use, so every
 * new session needs one system "Start now" tap. This just removes every step
 * except that tap.
 *
 * Two delivery paths, because launching an activity from a background broadcast
 * is blocked on Android 10+ unless "Display over other apps" is granted:
 *  - overlay granted  -> launch the consent dialog directly (auto popup).
 *  - overlay missing   -> post a high-priority "tap to re-arm" notification.
 */
class UnlockRearmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_USER_PRESENT) return

        val autoRecord = RearmPolicy.autoRecordEnabled
        val armed = RecordingService.isArmed
        val overlay = PermissionUtils.canDrawOverlays(context)
        AppLog.i("Rearm", "USER_PRESENT received (autoRecord=$autoRecord, armed=$armed, overlay=$overlay)")

        if (!autoRecord || armed) return

        AppLog.i("Rearm", "AUTO_REARM_ON_UNLOCK")
        if (overlay) {
            runCatching { ProjectionRequestActivity.request(context, ProjectionRequestActivity.PURPOSE_ARM) }
                .onFailure {
                    AppLog.w("Rearm", "Direct launch failed; posting notification instead")
                    postRearmNotification(context)
                }
        } else {
            AppLog.w("Rearm", "Overlay not granted; posting re-arm notification")
            postRearmNotification(context)
        }
    }

    private fun postRearmNotification(context: Context) {
        val tapIntent = PendingIntent.getActivity(
            context, 5,
            ProjectionRequestActivity.intent(context, ProjectionRequestActivity.PURPOSE_ARM),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, AutoRecorderApp.CHANNEL_CALL)
            .setSmallIcon(R.drawable.ic_record)
            .setContentTitle("Re-arm auto-record")
            .setContentText("Tap to grant screen capture so calls record again.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .notify(REARM_UNLOCK_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val REARM_UNLOCK_NOTIFICATION_ID = 1004
    }
}
