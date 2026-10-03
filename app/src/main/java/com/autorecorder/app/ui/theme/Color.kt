package com.autorecorder.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Approved global palette for Auto Recorder and Audio Helper.
 * Do not introduce new hex values in UI code — reference these tokens only.
 */
object AppColors {
    // Core brand
    val PrimaryNavy = Color(0xFF183153)
    val PrimaryBlue = Color(0xFF2563EB)
    val BlueLight = Color(0xFFEAF2FF)
    val BlueTint = Color(0xFFDCE9FF)

    // Surfaces & neutrals
    val Background = Color(0xFFF8FAFC)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceAlt = Color(0xFFF1F5F9)
    val Border = Color(0xFFE2E8F0)

    // Text
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)

    // Semantic
    val Success = Color(0xFF16A34A)
    val Warning = Color(0xFFD97706)
    val Error = Color(0xFFDC2626)
    val Info = Color(0xFF0284C7)

    // Media
    val AudioAccent = Color(0xFF4F46E5)
    val VideoAccent = Color(0xFF0F766E)

    // Derived (same hue family — not new palette colors)
    val OnPrimary = Surface
    val MediaScrim = TextPrimary.copy(alpha = 0.78f)
    val MediaScrimLight = Surface.copy(alpha = 0.92f)
    val VideoPreviewBackdrop = TextPrimary
    val DisabledSurface = Border
    val SwitchTrackUnchecked = Border

    /** Semantic status surfaces (12% accent on white — use only with matching accent icon/text). */
    fun statusSurface(accent: Color): Color = accent.copy(alpha = 0.12f)

    /** Recordings header gradient stops (navy → blue → indigo + soft washes). */
    val HeaderGradientSky = Color(0xFF60A5FA)
    val HeaderGradientLilac = Color(0xFFC7A7FF)
    val HeaderGradientBlush = Color(0xFFE8D5FF)

    val HeaderOnGradient = TextPrimary
    val HeaderMutedOnGradient = TextMuted
    val HeaderActionSurface = Surface.copy(alpha = 0.78f)
    val HeaderActionSurfaceEmphasis = Surface
    val ActiveAudioRowSurface = Color(0xFFF8F7FF)
    val ActiveAudioPlayerSurface = BlueLight.copy(alpha = 0.72f)
    val FrostedOnGradient = OnPrimary.copy(alpha = 0.15f)
}

/** @deprecated Use [AppColors.Error] */
val RecordRed = AppColors.Error
