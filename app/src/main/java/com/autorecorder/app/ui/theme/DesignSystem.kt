package com.autorecorder.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Shared spacing — prefer these over magic numbers in UI. */
object AppSpacing {
    val ScreenHorizontal = 16.dp
    val ScreenHorizontalWide = 20.dp
    val SectionGap = 12.dp
    val CardPadding = 12.dp
    val CardPaddingLarge = 16.dp
    val ListItemGap = 10.dp
    val BottomNavClearance = 88.dp
}

/** Shared corner radii. */
object AppShapes {
    val Card = RoundedCornerShape(14.dp)
    val CardLarge = RoundedCornerShape(16.dp)
    val Thumb = RoundedCornerShape(12.dp)
    val Chip = RoundedCornerShape(20.dp)
    val SegmentPill = RoundedCornerShape(10.dp)
    val SegmentTrack = RoundedCornerShape(12.dp)
    val TabPill = RoundedCornerShape(20.dp)
    val ButtonPill = RoundedCornerShape(24.dp)
    val NavIndicator = RoundedCornerShape(16.dp)
    val Badge = RoundedCornerShape(6.dp)
    val WaveBar = RoundedCornerShape(2.dp)
    val RecordingsTop = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp)
}

/** Icon circle backgrounds for helper/settings rows — palette-only. */
data class AppIconStyle(
    val icon: ImageVector,
    val background: Color,
    val tint: Color
)

/** Pastel mesh header — Recordings screen (lavender → sky → white). */
fun Modifier.recordingsHeaderBackground(): Modifier = drawBehind {
    val w = size.width
    val h = size.height.coerceAtLeast(1f)

    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0f to AppColors.HeaderGradientBlush,
                0.28f to AppColors.HeaderGradientLilac.copy(alpha = 0.92f),
                0.58f to AppColors.HeaderGradientSky.copy(alpha = 0.55f),
                0.88f to AppColors.Surface,
                1f to AppColors.Background
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.92f, h * 1.05f)
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AppColors.HeaderGradientLilac.copy(alpha = 0.65f),
                Color.Transparent
            ),
            center = Offset(w * 0.08f, h * 0.22f),
            radius = w * 0.62f
        ),
        radius = w * 0.62f,
        center = Offset(w * 0.08f, h * 0.22f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AppColors.HeaderGradientSky.copy(alpha = 0.5f),
                Color.Transparent
            ),
            center = Offset(w * 0.92f, h * 0.18f),
            radius = w * 0.58f
        ),
        radius = w * 0.58f,
        center = Offset(w * 0.92f, h * 0.18f)
    )

    val waveOne = Path().apply {
        moveTo(-w * 0.1f, h * 0.55f)
        cubicTo(w * 0.22f, h * 0.32f, w * 0.55f, h * 0.68f, w * 1.1f, h * 0.42f)
        lineTo(w * 1.1f, h)
        lineTo(-w * 0.1f, h)
        close()
    }
    drawPath(waveOne, AppColors.HeaderGradientSky.copy(alpha = 0.22f))

    val waveTwo = Path().apply {
        moveTo(0f, h * 0.72f)
        cubicTo(w * 0.3f, h * 0.48f, w * 0.65f, h * 0.78f, w, h * 0.58f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(waveTwo, AppColors.HeaderGradientLilac.copy(alpha = 0.18f))

    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                0.65f to AppColors.Surface.copy(alpha = 0.4f),
                1f to AppColors.Background
            ),
            startY = h * 0.55f,
            endY = h
        )
    )
}

/** Lavender → sky → blue (matches Recordings header). */
object AppBrushes {
    val recordingsMediaGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                AppColors.HeaderGradientLilac,
                AppColors.HeaderGradientSky,
                AppColors.PrimaryBlue
            ),
            start = Offset(0f, 0f),
            end = Offset(320f, 140f)
        )
}

object AppIconStyles {
    fun primary(icon: ImageVector) = AppIconStyle(icon, AppColors.BlueLight, AppColors.PrimaryBlue)
    fun navy(icon: ImageVector) = AppIconStyle(icon, AppColors.BlueTint, AppColors.PrimaryNavy)
    fun success(icon: ImageVector) = AppIconStyle(icon, AppColors.statusSurface(AppColors.Success), AppColors.Success)
    fun warning(icon: ImageVector) = AppIconStyle(icon, AppColors.statusSurface(AppColors.Warning), AppColors.Warning)
    fun info(icon: ImageVector) = AppIconStyle(icon, AppColors.statusSurface(AppColors.Info), AppColors.Info)
    fun audio(icon: ImageVector) = AppIconStyle(icon, AppColors.BlueLight, AppColors.AudioAccent)
    fun video(icon: ImageVector) = AppIconStyle(icon, AppColors.statusSurface(AppColors.VideoAccent), AppColors.VideoAccent)
    fun neutral(icon: ImageVector) = AppIconStyle(icon, AppColors.SurfaceAlt, AppColors.TextSecondary)
}
