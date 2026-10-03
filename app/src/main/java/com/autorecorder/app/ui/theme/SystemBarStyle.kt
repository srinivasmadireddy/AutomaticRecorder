package com.autorecorder.app.ui.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * When [lightIconsOnStatusBar] is true, status-bar icons are light (for dark/colored backgrounds).
 * Restores dark status-bar icons on dispose.
 */
@Composable
fun StatusBarIconStyle(
    lightIconsOnStatusBar: Boolean,
    transparentStatusBar: Boolean = false
) {
    val view = LocalView.current
    DisposableEffect(lightIconsOnStatusBar, transparentStatusBar) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !lightIconsOnStatusBar
        val previousStatusBarColor = window.statusBarColor
        if (transparentStatusBar) {
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
        }
        onDispose {
            controller.isAppearanceLightStatusBars = true
            if (transparentStatusBar) {
                @Suppress("DEPRECATION")
                window.statusBarColor = previousStatusBarColor
            }
        }
    }
}
