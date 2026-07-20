package com.autorecorder.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

/** A clickable modifier that also supports long-press, used by list rows. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.clickableWithLongPress(
    onClick: () -> Unit,
    onLongClick: () -> Unit
): Modifier = composed {
    combinedClickable(onClick = onClick, onLongClick = onLongClick)
}
