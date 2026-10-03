package com.autorecorder.app.ui.helper

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.autorecorder.app.R
import com.autorecorder.app.ui.permissions.PermissionsScreen

private val HelperNavBlue = Color(0xFF2196F3)
private enum class HelperTab(val route: String, val labelRes: Int, val icon: ImageVector) {
    SETUP("helper_setup", R.string.helper_nav_setup, Icons.Filled.Home),
    PERMISSIONS("helper_permissions", R.string.helper_nav_permissions, Icons.Filled.VerifiedUser)
}

@Composable
fun HelperAppScaffold() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route ?: HelperTab.SETUP.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                HelperTab.entries.forEach { tab ->
                    val selected = current == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(HelperTab.SETUP.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                tab.icon,
                                contentDescription = null,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        },
                        label = {
                            Text(
                                stringResource(tab.labelRes),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = HelperNavBlue,
                            selectedTextColor = HelperNavBlue,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = Color(0xFFE3F2FD)
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HelperTab.SETUP.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(HelperTab.SETUP.route) {
                HelperCompanionScreen(
                    onOpenPermissions = { navController.navigate(HelperTab.PERMISSIONS.route) }
                )
            }
            composable(HelperTab.PERMISSIONS.route) {
                PermissionsScreen(helperMode = true)
            }
        }
    }
}
