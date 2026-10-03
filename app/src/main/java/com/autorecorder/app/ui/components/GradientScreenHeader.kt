package com.autorecorder.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autorecorder.app.ui.theme.AppColors
import com.autorecorder.app.ui.theme.AppSpacing
import com.autorecorder.app.ui.theme.recordingsHeaderBackground

/**
 * Pastel mesh header (same as Recordings / Gallery) for main tab screens and detail headers.
 */
@Composable
fun GradientScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleFontSize: TextUnit = 26.sp,
    compactTitle: Boolean = false,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(
        modifier
            .fillMaxWidth()
            .recordingsHeaderBackground()
            .statusBarsPadding()
            .padding(horizontal = AppSpacing.ScreenHorizontal)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navigationIcon?.invoke()
            Column(
                Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    title,
                    fontSize = titleFontSize,
                    fontWeight = if (compactTitle) FontWeight.SemiBold else FontWeight.Bold,
                    color = AppColors.HeaderOnGradient,
                    maxLines = if (compactTitle) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.padding(top = 4.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            actions()
        }
    }
}
