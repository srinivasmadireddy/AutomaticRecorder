package com.autorecorder.app.recorder

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.autorecorder.app.security.LockGate
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog

/**
 * Shown OVER the lock screen when a call is detected but the projection was
 * revoked. It wakes the display, requests keyguard dismissal (if possible), and
 * immediately launches Android's own screen-capture consent dialog. The user's
 * ONLY action is tapping the system "Start now" button; on grant, the service
 * re-arms and (if the call is still active) records automatically.
 *
 * This does NOT bypass anything — consent is still the system dialog. It only
 * removes the need to unlock, open the app, and press Arm.
 */
class ProjectionRearmActivity : ComponentActivity() {

    private lateinit var projectionManager: MediaProjectionManager

    private val consentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            AppLog.i("Rearm", "PROJECTION_GRANTED")
            ProjectionToken.store(result.resultCode, result.data!!)
            // handleArm() will consume the PendingRecording and start recording
            // automatically if the call is still active.
            RecordingService.arm(this)
        } else {
            AppLog.w("Rearm", "PROJECTION_DENIED")
            PendingRecording.clear()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Appear over the lock screen and turn the display on.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        LockGate.suppressNextReLock = true

        setContentView(buildLoadingView())

        // Clear the full-screen wake notification that launched us.
        runCatching {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .cancel(RecordingService.REARM_NOTIFICATION_ID)
        }

        // Ask to dismiss the keyguard if possible (on a secure keyguard the system
        // may show the bouncer; on a non-secure one it dismisses silently).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            runCatching {
                km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() { AppLog.i("Rearm", "KEYGUARD_DISMISSED") }
                    override fun onDismissCancelled() { AppLog.w("Rearm", "KEYGUARD_DISMISS_CANCELLED") }
                    override fun onDismissError() { AppLog.w("Rearm", "KEYGUARD_DISMISS_ERROR") }
                })
            }
        }

        projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        AppLog.i("Rearm", "PROJECTION_DIALOG_SHOWN")
        // Full-screen only — no "share a single app" option.
        runCatching { consentLauncher.launch(projectionManager.fullScreenCaptureIntent()) }
            .onFailure {
                AppLog.e("Rearm", "Failed to launch consent dialog", it)
                PendingRecording.clear()
                finish()
            }
    }

    private fun buildLoadingView(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xE6000000.toInt())
            addView(ProgressBar(this@ProjectionRearmActivity))
            addView(TextView(this@ProjectionRearmActivity).apply {
                text = "Preparing to record the call…\nTap “Start now” to begin."
                setTextColor(Color.WHITE)
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(48, 48, 48, 48)
            })
        }

    companion object {
        private const val EXTRA_SOURCE = "extra_source"

        fun intent(context: Context, source: com.autorecorder.app.model.CallSource): Intent =
            Intent(context, ProjectionRearmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_SOURCE, source.name)
            }
    }
}
