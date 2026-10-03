package com.autorecorder.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.autorecorder.app.ui.components.GradientScreenHeader
import com.autorecorder.app.ui.theme.AppColors
import com.autorecorder.app.ui.theme.StatusBarIconStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.autorecorder.app.model.RecordingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenLogs: () -> Unit,
    onOpenPermissions: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Re-check permission status whenever the screen resumes.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }

    val isRecording = state.recordingState is RecordingState.Recording

    StatusBarIconStyle(lightIconsOnStatusBar = false, transparentStatusBar = true)

    Scaffold(
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            GradientScreenHeader(title = "Automatic Recorder")
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Status banner
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isRecording) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Filled.FiberManualRecord,
                        contentDescription = null,
                        tint = if (isRecording) com.autorecorder.app.ui.theme.AppColors.Error
                        else MaterialTheme.colorScheme.outline
                    )
                    Column {
                        Text(
                            text = if (isRecording) "Recording in progress" else "Idle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when (val s = state.recordingState) {
                                is RecordingState.Recording -> "Source: ${s.source.displayName}"
                                is RecordingState.Error -> "Last error: ${s.message}"
                                else -> "Waiting for a call or a manual start"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Quick stats
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Today", "${state.todayCount}", "recordings", Modifier.weight(1f))
                StatCard("Storage", state.storageUsed, "used", Modifier.weight(1f))
            }

            // Armed-state banner: only relevant when auto-record is enabled.
            if (state.autoRecordEnabled) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.armed) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp).fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                if (state.armed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (state.armed) com.autorecorder.app.ui.theme.AppColors.Success
                                else com.autorecorder.app.ui.theme.AppColors.Error
                            )
                            Text(
                                if (state.armed) "Active — armed and waiting for calls"
                                else "Auto-record is ON but not active",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!state.armed) {
                            Text(
                                "The screen-capture session isn't running (app restarted or stopped by battery settings). Tap Arm to grant capture once — then calls record automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Button(
                                onClick = viewModel::armNow,
                                modifier = Modifier.padding(top = 10.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Text("  Arm now", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }
            }

            // Auto-record toggle
            Card {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto-record calls", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Starts a recording automatically when an enabled call is detected. The system recording indicator is always shown.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.autoRecordEnabled,
                        onCheckedChange = viewModel::toggleAutoRecord
                    )
                }
            }

            // Quick record button
            Button(
                onClick = viewModel::quickRecordToggle,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(
                    if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                    contentDescription = null
                )
                Spacer(Modifier.height(0.dp))
                Text(
                    if (isRecording) "  Stop recording" else "  Quick record (screen)",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            if (!state.permissionsReady) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Some permissions are missing", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Grant microphone and notification permissions so recording works reliably.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = onOpenPermissions) { Text("Review permissions") }
                    }
                }
            }

            TextButton(onClick = onOpenLogs) { Text("View activity & logs") }

            Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}
