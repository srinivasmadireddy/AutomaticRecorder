package com.autorecorder.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.autorecorder.app.repository.ThemeMode

private val BrandLightColors = lightColorScheme(
    primary = AppColors.PrimaryBlue,
    onPrimary = AppColors.OnPrimary,
    primaryContainer = AppColors.BlueLight,
    onPrimaryContainer = AppColors.PrimaryBlue,
    secondary = AppColors.PrimaryNavy,
    onSecondary = AppColors.OnPrimary,
    secondaryContainer = AppColors.BlueTint,
    onSecondaryContainer = AppColors.PrimaryNavy,
    tertiary = AppColors.Info,
    onTertiary = AppColors.OnPrimary,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.SurfaceAlt,
    onSurfaceVariant = AppColors.TextSecondary,
    outline = AppColors.Border,
    outlineVariant = AppColors.Border,
    error = AppColors.Error,
    onError = AppColors.OnPrimary,
    surfaceContainerLowest = AppColors.Surface,
    surfaceContainerLow = AppColors.Background,
    surfaceContainer = AppColors.SurfaceAlt,
    surfaceContainerHigh = AppColors.SurfaceAlt,
    surfaceContainerHighest = AppColors.Border
)

private val BrandDarkColors = darkColorScheme(
    primary = AppColors.PrimaryBlue,
    onPrimary = AppColors.OnPrimary,
    primaryContainer = AppColors.PrimaryNavy,
    onPrimaryContainer = AppColors.BlueLight,
    secondary = AppColors.BlueTint,
    onSecondary = AppColors.TextPrimary,
    background = AppColors.TextPrimary,
    onBackground = AppColors.SurfaceAlt,
    surface = AppColors.PrimaryNavy,
    onSurface = AppColors.SurfaceAlt,
    surfaceVariant = AppColors.PrimaryNavy,
    onSurfaceVariant = AppColors.TextMuted,
    outline = AppColors.TextSecondary,
    error = AppColors.Error,
    onError = AppColors.OnPrimary,
    surfaceContainerLow = AppColors.TextPrimary,
    surfaceContainer = AppColors.PrimaryNavy
)

@Composable
fun AutoRecorderTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> BrandDarkColors
        else -> BrandLightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
