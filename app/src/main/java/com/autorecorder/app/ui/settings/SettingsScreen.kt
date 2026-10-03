package com.autorecorder.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.autorecorder.app.ui.components.GradientScreenHeader
import com.autorecorder.app.ui.theme.AppColors
import com.autorecorder.app.ui.theme.StatusBarIconStyle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.R
import com.autorecorder.app.model.CallSource
import com.autorecorder.app.model.RecordingResolution
import com.autorecorder.app.repository.ThemeMode
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onOpenLogs: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lockEnabled by viewModel.lockEnabled.collectAsStateWithLifecycle()
    val reLockOnBackground by viewModel.reLockOnBackground.collectAsStateWithLifecycle()
    val helperPing by viewModel.helperPing.collectAsStateWithLifecycle()

    var showSetPin by remember { mutableStateOf(false) }
    var showChangePin by remember { mutableStateOf(false) }
    var showDisable by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    StatusBarIconStyle(lightIconsOnStatusBar = false, transparentStatusBar = true)

    Scaffold(
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            GradientScreenHeader(title = "Settings")
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
            SectionHeader("Recording")
            SwitchRow(
                "Auto-record calls",
                "Start recording automatically when an enabled call is detected.",
                settings.autoRecordEnabled,
                viewModel::setAutoRecord
            )
            SwitchRow(
                "Record microphone",
                "Include call audio when possible. On Samsung with speaker already on, the app uses plain microphone pickup while screen recording. If audio is still silent, WhatsApp may reserve the mic during capture (Cube often records audio-only or uses its Helper app).",
                settings.recordMicrophone,
                viewModel::setRecordMic
            )

            if (!BuildConfig.IS_HELPER_APP) {
                SectionHeader(stringResource(R.string.settings_helper_title))
                SwitchRow(
                    stringResource(R.string.settings_helper_use),
                    stringResource(R.string.settings_helper_use_desc),
                    settings.useVoipAudioHelper,
                    viewModel::setUseVoipAudioHelper
                )
                val statusText = when {
                    helperPing == null -> "Checking helper…"
                    !helperPing!!.installed ->
                        stringResource(R.string.settings_helper_status_missing)
                    !helperPing!!.versionSupported ->
                        stringResource(R.string.settings_helper_status_old, helperPing!!.versionCode)
                    else ->
                        stringResource(R.string.settings_helper_status_ready, helperPing!!.versionCode)
                }
                Text(
                    statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                AssistChip(
                    onClick = { viewModel.refreshHelperStatus() },
                    label = { Text(stringResource(R.string.settings_helper_test)) },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            SectionHeader("Sources for auto-record")
            Text(
                "Choose which apps trigger automatic recording. Detection relies on Android's supported signals and can be unreliable for some apps.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            val enabledCount = settings.enabledSources.count { it in CallSource.toggleable }
            val totalCount = CallSource.toggleable.size
            Text(
                "$enabledCount of $totalCount enabled",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                AssistChip(
                    onClick = { viewModel.selectAllSources() },
                    label = { Text("Select all") }
                )
                AssistChip(
                    onClick = { viewModel.clearAllSources() },
                    label = { Text("Clear all") }
                )
                AssistChip(
                    onClick = { viewModel.selectMessagingPreset() },
                    label = { Text("WhatsApp & chat") }
                )
            }
            CallSource.toggleable.forEach { source ->
                val on = source in settings.enabledSources
                SourceSwitchRow(
                    title = source.displayName,
                    subtitle = if (on) "Auto-record when this app calls" else "Off — won't trigger recording",
                    checked = on,
                    onCheckedChange = { enabled -> viewModel.setSourceEnabled(source, enabled) }
                )
            }

            SectionHeader("Video quality")
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                RecordingResolution.entries.forEach { res ->
                    FilterChip(
                        selected = settings.resolution == res,
                        onClick = { viewModel.setResolution(res) },
                        label = { Text(res.label) }
                    )
                }
            }
            Text(
                "Bitrate: ${settings.bitrate / 1_000_000f} Mbps",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )

            SectionHeader("Storage")
            Text(
                "Maximum storage: ${settings.maxStorageMb} MB",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                listOf(1024, 2048, 4096, 8192).forEach { mb ->
                    FilterChip(
                        selected = settings.maxStorageMb == mb,
                        onClick = { viewModel.setMaxStorage(mb) },
                        label = { Text("${mb / 1024} GB") }
                    )
                }
            }
            SwitchRow(
                "Delete old recordings when full",
                "Automatically remove the oldest recordings once the storage cap is reached.",
                settings.deleteOldWhenFull,
                viewModel::setDeleteOld
            )

            SectionHeader("Appearance")
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.darkMode == mode,
                        onClick = { viewModel.setDarkMode(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            SwitchRow(
                "Dynamic color",
                "Use Material You colors from your wallpaper (Android 12+).",
                settings.dynamicColor,
                viewModel::setDynamicColor
            )

            SectionHeader("Security")
            SwitchRow(
                "App lock (6-digit PIN)",
                if (lockEnabled) "A PIN is required to open the app." else "Require a 6-digit PIN to open the app.",
                lockEnabled
            ) { turnOn ->
                if (turnOn) showSetPin = true else showDisable = true
            }
            if (lockEnabled) {
                AssistChip(onClick = { showChangePin = true }, label = { Text("Change PIN") })
                SwitchRow(
                    "Lock when app goes to background",
                    "Re-ask for the PIN each time you return to the app, not just on launch.",
                    reLockOnBackground,
                    viewModel::setReLockOnBackground
                )
            }

            SectionHeader("Diagnostics")
            AssistChip(onClick = onOpenLogs, label = { Text("Open activity & logs") })

            Divider(Modifier.padding(vertical = 16.dp))
            Text(
                "Reminder: Recording people without their knowledge may require their consent depending on your local laws. This app always shows the system recording indicator.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            }
        }
    }

    if (showSetPin) {
        SetPinDialog(
            title = "Set app PIN",
            onDismiss = { showSetPin = false; pinError = null },
            onConfirm = { pin -> viewModel.setPin(pin); showSetPin = false; pinError = null }
        )
    }
    if (showChangePin) {
        ChangePinDialog(
            error = pinError,
            onDismiss = { showChangePin = false; pinError = null },
            onConfirm = { current, new ->
                viewModel.changePin(current, new) { ok ->
                    if (ok) { showChangePin = false; pinError = null }
                    else pinError = "Current PIN is incorrect"
                }
            }
        )
    }
    if (showDisable) {
        DisablePinDialog(
            error = pinError,
            onDismiss = { showDisable = false; pinError = null },
            onConfirm = { current ->
                viewModel.disableLock(current) { ok ->
                    if (ok) { showDisable = false; pinError = null }
                    else pinError = "Incorrect PIN"
                }
            }
        )
    }
}

private const val PIN_LEN = 6
private fun String.isValidPin() = length == PIN_LEN && all { it.isDigit() }

@Composable
private fun PinField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> if (input.length <= PIN_LEN && input.all { it.isDigit() }) onValueChange(input) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SetPinDialog(title: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val mismatch = confirm.isNotEmpty() && pin != confirm
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                Text("Choose a 6-digit PIN.", style = MaterialTheme.typography.bodySmall)
                PinField(pin, { pin = it }, "New PIN")
                PinField(confirm, { confirm = it }, "Confirm PIN")
                if (mismatch) Text("PINs don't match", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = pin.isValidPin() && pin == confirm,
                onClick = { onConfirm(pin) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChangePinDialog(error: String?, onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change PIN") },
        text = {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                PinField(current, { current = it }, "Current PIN")
                PinField(pin, { pin = it }, "New PIN")
                PinField(confirm, { confirm = it }, "Confirm new PIN")
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = current.isValidPin() && pin.isValidPin() && pin == confirm,
                onClick = { onConfirm(current, pin) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DisablePinDialog(error: String?, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var current by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Turn off app lock") },
        text = {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                Text("Enter your current PIN to disable the lock.", style = MaterialTheme.typography.bodySmall)
                PinField(current, { current = it }, "Current PIN")
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = current.isValidPin(), onClick = { onConfirm(current) }) { Text("Turn off") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SourceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                color = if (checked) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                }
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
