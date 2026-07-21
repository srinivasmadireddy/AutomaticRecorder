package com.autorecorder.app.recorder

import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build

/**
 * Builds the screen-capture consent intent, restricted to the ENTIRE display so
 * the system dialog only offers "Share screen" — the "Share a single app" option
 * is removed.
 *
 * On Android 14+ this is done with MediaProjectionConfig.createConfigForDefaultDisplay(),
 * which restricts the user to sharing the whole screen. On older versions the
 * single-app option didn't exist, so the plain intent already captures the full
 * screen.
 */
fun MediaProjectionManager.fullScreenCaptureIntent(): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
    } else {
        createScreenCaptureIntent()
    }
