package com.autorecorder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.autorecorder.app.ui.gallery.GalleryScreen
import com.autorecorder.app.ui.home.HomeScreen
import com.autorecorder.app.ui.logs.LogsScreen
import com.autorecorder.app.ui.navigation.Routes
import com.autorecorder.app.ui.navigation.TopDestination
import com.autorecorder.app.ui.permissions.PermissionsScreen
import com.autorecorder.app.ui.player.PlayerScreen
import com.autorecorder.app.ui.settings.SettingsScreen

@Composable
fun AppScaffold() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Hide the bottom bar on full-screen detail routes (player, logs).
    val showBottomBar = TopDestination.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Color.White) {
                    TopDestination.entries.forEach { dest ->
                        val selected = backStackEntry?.destination?.hierarchy?.any {
                            it.route == dest.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (selected) {
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFFE3F2FD))
                                            .padding(horizontal = 18.dp, vertical = 6.dp)
                                    ) {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                } else {
                                    Icon(dest.icon, contentDescription = dest.label)
                                }
                            },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TopDestination.HOME.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(TopDestination.HOME.route) {
                HomeScreen(
                    onOpenLogs = { navController.navigate(Routes.LOGS) },
                    onOpenPermissions = { navController.navigate(TopDestination.PERMISSIONS.route) }
                )
            }
            composable(TopDestination.GALLERY.route) {
                GalleryScreen(onOpenPlayer = { id -> navController.navigate(Routes.player(id)) })
            }
            composable(TopDestination.PERMISSIONS.route) {
                PermissionsScreen()
            }
            composable(TopDestination.SETTINGS.route) {
                SettingsScreen(onOpenLogs = { navController.navigate(Routes.LOGS) })
            }
            composable(
                route = Routes.PLAYER,
                arguments = listOf(navArgument("recordingId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("recordingId") ?: -1L
                PlayerScreen(recordingId = id, onBack = { navController.popBackStack() })
            }
            composable(Routes.LOGS) {
                LogsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
