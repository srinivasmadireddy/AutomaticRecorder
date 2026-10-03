package com.autorecorder.app.helper

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.autorecorder.app.AutoRecorderApp
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.R
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog

/**
 * Exported entry point on the Audio Helper APK. The main app starts/stops VoIP
 * capture here so MediaProjection never runs in the helper process.
 *
 * Every [ContextCompat.startForegroundService] to this class must call
 * [startForeground] before doing any other work (Android 12+ deadline).
 */
class AudioHelperControlService : LifecycleService() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (!BuildConfig.IS_HELPER_APP) {
            stopSelf()
            return START_NOT_STICKY
        }
        promoteForegroundImmediately()

        when (intent?.action) {
            AudioHelperContract.ACTION_PING -> {
                AppLog.i("AudioHelper", "PING ok version=${BuildConfig.VERSION_CODE}")
                stopControlService()
            }
            AudioHelperContract.ACTION_START_VOIP -> forwardToRecording(RecordingService.ACTION_VOIP_REMOTE_START, intent)
            AudioHelperContract.ACTION_STOP_VOIP -> forwardToRecording(RecordingService.ACTION_VOIP_REMOTE_STOP, intent)
            else -> {
                AppLog.w("AudioHelper", "Unknown control action: ${intent?.action}")
                stopControlService()
            }
        }
        return START_NOT_STICKY
    }

    private fun promoteForegroundImmediately() {
        val notification = NotificationCompat.Builder(this, AutoRecorderApp.CHANNEL_RECORDING)
            .setContentTitle(getString(R.string.notif_service_title))
            .setContentText(getString(R.string.notif_service_text))
            .setSmallIcon(R.drawable.ic_record)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setSilent(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    CONTROL_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(CONTROL_NOTIFICATION_ID, notification)
            }
        } catch (t: Throwable) {
            AppLog.e("AudioHelper", "Control service startForeground failed: ${t.message}", t)
        }
    }

    private fun forwardToRecording(recordingAction: String, source: Intent) {
        val inner = Intent(this, RecordingService::class.java).apply {
            action = recordingAction
            source.extras?.let { putExtras(it) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(this, inner)
        } else {
            startService(inner)
        }
        stopControlService()
    }

    private fun stopControlService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(Service.STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    companion object {
        private const val CONTROL_NOTIFICATION_ID = 1002
    }
}
