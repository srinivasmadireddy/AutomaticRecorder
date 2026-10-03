package com.autorecorder.app.ui.permissions

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.autorecorder.app.ui.components.GradientScreenHeader
import com.autorecorder.app.ui.theme.AppColors
import com.autorecorder.app.ui.theme.StatusBarIconStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.autorecorder.app.util.PermissionUtils
import com.autorecorder.app.BuildConfig

/**
 * A permission can either be a standard runtime permission (grantable via the
 * in-app system dialog, no Settings trip) or a "special access" grant that
 * Android only allows the user to enable from a system screen.
 *
 * We NEVER attempt to grant anything silently — that is not possible without
 * root/exploits, and this app stays within documented APIs. Instead we make the
 * runtime grants one-tap in-app and take the user straight to the right system
 * screen for the special-access ones.
 */
internal sealed interface PermKind {
    data class Runtime(val permission: String) : PermKind
    data class SpecialAccess(val settingsIntent: () -> Intent) : PermKind
}

internal data class PermItem(
    val title: String,
    val why: String,
    val granted: Boolean,
    val kind: PermKind
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(helperMode: Boolean = BuildConfig.IS_HELPER_APP) {
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }

    // Re-read statuses when returning from a system dialog/screen.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshKey++ }

    // Launcher for a single runtime permission (in-app system dialog).
    val singleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshKey++ }

    // Launcher for requesting ALL runtime permissions at once ("Grant all").
    val multiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshKey++ }

    val runtimePermissions = remember(helperMode) {
        buildList {
            add(android.Manifest.permission.RECORD_AUDIO)
            if (!helperMode) {
                add(android.Manifest.permission.READ_PHONE_STATE)
                add(android.Manifest.permission.READ_CALL_LOG)
                add(android.Manifest.permission.READ_CONTACTS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val items = remember(refreshKey, helperMode) {
        buildList {
            add(
                PermItem(
                    "Microphone",
                    if (helperMode) "Required to capture WhatsApp and chat call audio for the main app."
                    else "Needed to include the device mic in recordings.",
                    PermissionUtils.hasMicrophone(context),
                    PermKind.Runtime(android.Manifest.permission.RECORD_AUDIO)
                )
            )
            add(
                PermItem(
                    "Notifications",
                    "Required to show the ongoing recording notification (Android 13+).",
                    PermissionUtils.hasNotificationPermission(context),
                    PermKind.Runtime(android.Manifest.permission.POST_NOTIFICATIONS)
                )
            )
            if (!helperMode) {
                add(
                    PermItem(
                        "Phone state",
                        "Lets the app detect when a native phone call starts and ends.",
                        PermissionUtils.hasPhoneState(context),
                        PermKind.Runtime(android.Manifest.permission.READ_PHONE_STATE)
                    )
                )
                add(
                    PermItem(
                        "Call log",
                        "Resolves the number and direction of native phone calls for the recording history.",
                        PermissionUtils.hasCallLog(context),
                        PermKind.Runtime(android.Manifest.permission.READ_CALL_LOG)
                    )
                )
                add(
                    PermItem(
                        "Contacts",
                        "Shows the saved contact name and photo for native calls instead of a raw number.",
                        PermissionUtils.hasContacts(context),
                        PermKind.Runtime(android.Manifest.permission.READ_CONTACTS)
                    )
                )
            }
            add(
                PermItem(
                    "Notification access",
                    if (helperMode) "Lets Auto Recorder know when a chat app call starts (via call notifications)."
                    else "Detects VoIP app calls via their call notifications. Android only lets you enable this from its own screen.",
                    PermissionUtils.hasNotificationListenerAccess(context),
                    PermKind.SpecialAccess { Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") }
                )
            )
            add(
                PermItem(
                    "Accessibility (optional)",
                    "Improves call detection for apps with inconsistent notifications. Android only lets you enable this from its own screen.",
                    PermissionUtils.hasAccessibilityAccess(context),
                    PermKind.SpecialAccess { Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
                )
            )
            add(
                PermItem(
                    "Ignore battery optimization",
                    if (helperMode) "Keeps the helper running when Auto Recorder starts a VoIP recording."
                    else "Strongly recommended: keeps the armed recording session and call detection alive in the background. Your phone otherwise kills them.",
                    PermissionUtils.isIgnoringBatteryOptimizations(context),
                    PermKind.SpecialAccess {
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = android.net.Uri.parse("package:${context.packageName}")
                        }
                    }
                )
            )
            if (!helperMode) {
                add(
                    PermItem(
                        "Full-screen alerts (record while locked)",
                        "Required so the app can show the one-tap re-arm screen over the lock screen when a call arrives while locked. Android keeps this off by default.",
                        PermissionUtils.canUseFullScreenIntent(context),
                        PermKind.SpecialAccess {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                    data = android.net.Uri.parse("package:${context.packageName}")
                                }
                            } else {
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = android.net.Uri.fromParts("package", context.packageName, null)
                                }
                            }
                        }
                    )
                )
                add(
                    PermItem(
                        "Display over other apps",
                        "Lets the app auto-open the re-arm screen right after you unlock, so you only tap “Start now”. Without it, unlock re-arm may be blocked in the background.",
                        PermissionUtils.canDrawOverlays(context),
                        PermKind.SpecialAccess {
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                data = android.net.Uri.parse("package:${context.packageName}")
                            }
                        }
                    )
                )
            }
        }
    }

    val allRuntimeGranted = items
        .filter { it.kind is PermKind.Runtime }
        .all { it.granted }

    if (helperMode) {
        HelperPermissionsContent(
            items = items,
            allRuntimeGranted = allRuntimeGranted,
            onGrantAll = { multiLauncher.launch(runtimePermissions.toTypedArray()) },
            onGrantRuntime = { singleLauncher.launch(it) },
            onOpenSpecialAccess = { context.startActivity(it) }
        )
        return
    }

    StatusBarIconStyle(lightIconsOnStatusBar = false, transparentStatusBar = true)

    Scaffold(
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            GradientScreenHeader(title = "Permissions")
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
            Text(
                "Screen capture always uses Android's own MediaProjection consent dialog, shown each session. " +
                    "The permissions below are standard, user-granted access — nothing is granted silently.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Button(
                onClick = { multiLauncher.launch(runtimePermissions.toTypedArray()) },
                enabled = !allRuntimeGranted,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Text(
                    if (allRuntimeGranted) "  Core permissions granted" else "  Grant all (mic, notifications, phone)",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Text(
                "\"Grant all\" covers the standard permissions in one prompt. Notification access and accessibility must still be switched on from their system screen — that's an Android rule no app can skip.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            items.forEach { item ->
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Row(
                        Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (item.granted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (item.granted) com.autorecorder.app.ui.theme.AppColors.Success
                            else MaterialTheme.colorScheme.outline
                        )
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(item.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!item.granted) {
                                when (val kind = item.kind) {
                                    is PermKind.Runtime -> OutlinedButton(
                                        onClick = { singleLauncher.launch(kind.permission) },
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) { Text("Grant") }

                                    is PermKind.SpecialAccess -> OutlinedButton(
                                        onClick = { context.startActivity(kind.settingsIntent()) },
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) { Text("Open system screen") }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
