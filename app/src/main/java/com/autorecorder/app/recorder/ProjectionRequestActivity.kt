package com.autorecorder.app.recorder

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.autorecorder.app.security.LockGate
import com.autorecorder.app.service.RecordingService
import com.autorecorder.app.util.AppLog

/**
 * Transparent, no-UI activity that shows the SYSTEM MediaProjection consent
 * dialog and hands the token to [RecordingService].
 *
 * Purpose:
 *  - ARM: user turned auto-record on. We arm a persistent session so calls can
 *    record without prompting again.
 *  - ONESHOT: user tapped "quick record" while auto-record is off.
 *
 * The consent dialog is Android's own and cannot be skipped or hidden.
 */
class ProjectionRequestActivity : ComponentActivity() {

    private lateinit var projectionManager: MediaProjectionManager

    private val launcher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ProjectionToken.store(result.resultCode, result.data!!)
            when (intent.getStringExtra(EXTRA_PURPOSE)) {
                PURPOSE_ARM -> {
                    AppLog.i("ProjectionRequest", "Consent granted; arming session")
                    RecordingService.arm(this)
                }
                else -> {
                    AppLog.i("ProjectionRequest", "Consent granted; one-shot record")
                    RecordingService.recordOneShot(this)
                }
            }
        } else {
            AppLog.w("ProjectionRequest", "User cancelled MediaProjection consent")
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        // Full-screen only — no "share a single app" option.
        launcher.launch(projectionManager.fullScreenCaptureIntent())
    }

    companion object {
        private const val EXTRA_PURPOSE = "extra_purpose"
        const val PURPOSE_ARM = "arm"
        const val PURPOSE_ONESHOT = "oneshot"

        fun intent(context: Context, purpose: String): Intent =
            Intent(context, ProjectionRequestActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(EXTRA_PURPOSE, purpose)
            }

        fun request(context: Context, purpose: String) {
            // Showing the system consent dialog briefly backgrounds the app;
            // don't let that trigger a re-lock of the PIN screen.
            LockGate.suppressNextReLock = true
            context.startActivity(intent(context, purpose))
        }
    }
}
