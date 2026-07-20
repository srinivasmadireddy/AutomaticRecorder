package com.autorecorder.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector

/** Top-level bottom-nav destinations. */
enum class TopDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home),
    GALLERY("gallery", "Gallery", Icons.Filled.VideoLibrary),
    PERMISSIONS("permissions", "Permissions", Icons.Filled.VerifiedUser),
    SETTINGS("settings", "Settings", Icons.Filled.Settings)
}

object Routes {
    const val PLAYER = "player/{recordingId}"
    const val LOGS = "logs"
    fun player(id: Long) = "player/$id"
}
