package com.autorecorder.app.ui.gallery

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.autorecorder.app.R
import com.autorecorder.app.model.CallSource

@DrawableRes
fun CallSource.drawableRes(): Int = when (this) {
    CallSource.WHATSAPP, CallSource.WHATSAPP_BUSINESS -> R.drawable.ic_source_whatsapp
    CallSource.PHONE -> R.drawable.ic_source_phone
    CallSource.TELEGRAM -> R.drawable.ic_source_telegram
    CallSource.MESSENGER -> R.drawable.ic_source_messenger
    CallSource.INSTAGRAM -> R.drawable.ic_source_instagram
    CallSource.GOOGLE_MEET -> R.drawable.ic_source_meet
    CallSource.ZOOM, CallSource.TEAMS, CallSource.SIGNAL, CallSource.SKYPE, CallSource.MANUAL ->
        R.drawable.ic_source_app
}

@Composable
fun CallSourceIcon(
    source: CallSource,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(source.drawableRes()),
        contentDescription = source.displayName,
        modifier = modifier.size(size),
        tint = Color.Unspecified
    )
}
