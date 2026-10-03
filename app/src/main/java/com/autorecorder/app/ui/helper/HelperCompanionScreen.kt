package com.autorecorder.app.ui.helper

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autorecorder.app.R
import com.autorecorder.app.model.RecordingState

private val HelperCardShape = RoundedCornerShape(16.dp)
private val HelperPrimaryBlue = Color(0xFF2196F3)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelperCompanionScreen(
    onOpenPermissions: () -> Unit,
    viewModel: HelperCompanionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }

    val isRecording = state.recordingState is RecordingState.Recording

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                stringResource(R.string.helper_app_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.helper_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
            )

            HelperStatusInfoCard(
                isRecording = isRecording,
                recordingSourceName = (state.recordingState as? RecordingState.Recording)?.source?.displayName,
                readyForLinkedUse = state.readyForLinkedUse,
                mainAppInstalled = state.mainAppInstalled,
                passiveWhenMainInstalled = state.passiveWhenMainInstalled,
                onChevronClick = {
                    if (state.mainAppInstalled) viewModel.openMainApp()
                }
            )

            HelperRequiredAccessCard(
                micGranted = state.micGranted,
                notificationsGranted = state.notificationsGranted,
                notificationListenerGranted = state.notificationListenerGranted,
                onOpenPermissions = onOpenPermissions
            )

            HelperToggleSettingCard(
                icon = Icons.Filled.Videocam,
                iconBackground = Color(0xFFFFF3E0),
                iconTint = Color(0xFFF57C00),
                title = stringResource(R.string.settings_helper_passive),
                description = stringResource(R.string.helper_passive_short_desc),
                checked = state.passiveWhenMainInstalled,
                onCheckedChange = viewModel::setPassiveWhenMainInstalled
            )

            if (!state.passiveWhenMainInstalled || !state.mainAppInstalled) {
                HelperToggleSettingCard(
                    icon = Icons.Filled.PhoneAndroid,
                    iconBackground = Color(0xFFE8EAF6),
                    iconTint = Color(0xFF5C6BC0),
                    title = stringResource(R.string.helper_standalone_toggle),
                    description = stringResource(R.string.helper_standalone_desc),
                    checked = state.standaloneAutoRecord,
                    onCheckedChange = viewModel::setStandaloneAutoRecord
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HelperStatusInfoCard(
    isRecording: Boolean,
    recordingSourceName: String?,
    readyForLinkedUse: Boolean,
    mainAppInstalled: Boolean,
    passiveWhenMainInstalled: Boolean,
    onChevronClick: () -> Unit
) {
    val title = when {
        isRecording -> stringResource(R.string.helper_status_recording)
        readyForLinkedUse -> stringResource(R.string.helper_status_ready)
        mainAppInstalled && passiveWhenMainInstalled -> stringResource(R.string.helper_status_setup)
        else -> stringResource(R.string.helper_status_standalone)
    }
    val subtitle = when {
        isRecording && recordingSourceName != null ->
            stringResource(R.string.helper_status_recording_detail, recordingSourceName)
        readyForLinkedUse -> stringResource(R.string.helper_status_ready_detail)
        mainAppInstalled && !readyForLinkedUse ->
            stringResource(R.string.helper_permissions_subtitle)
        else -> stringResource(R.string.helper_main_missing)
    }
    val iconBg = when {
        isRecording -> Color(0xFFFFEBEE)
        readyForLinkedUse -> Color(0xFFE8F5E9)
        else -> Color(0xFFE3F2FD)
    }
    val iconTint = when {
        isRecording -> Color(0xFFE53935)
        readyForLinkedUse -> Color(0xFF388E3C)
        else -> Color(0xFF1976D2)
    }
    val statusIcon = when {
        isRecording -> Icons.Filled.FiberManualRecord
        readyForLinkedUse -> Icons.Filled.CheckCircle
        else -> Icons.Filled.PhoneAndroid
    }

    HelperSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (mainAppInstalled) Modifier.clickable(onClick = onChevronClick) else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HelperIconCircle(icon = statusIcon, background = iconBg, tint = iconTint)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun HelperRequiredAccessCard(
    micGranted: Boolean,
    notificationsGranted: Boolean,
    notificationListenerGranted: Boolean,
    onOpenPermissions: () -> Unit
) {
    HelperSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                stringResource(R.string.helper_permissions_heading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.helper_permissions_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            HelperPermissionRow(
                icon = Icons.Filled.Mic,
                iconBackground = Color(0xFFE8F5E9),
                iconTint = Color(0xFF388E3C),
                title = stringResource(R.string.helper_perm_mic),
                description = stringResource(R.string.helper_perm_mic_desc),
                granted = micGranted,
                onClick = onOpenPermissions
            )
            HelperPermissionRow(
                icon = Icons.Filled.Notifications,
                iconBackground = Color(0xFFE3F2FD),
                iconTint = Color(0xFF1976D2),
                title = stringResource(R.string.helper_perm_notifications),
                description = stringResource(R.string.helper_perm_notifications_desc),
                granted = notificationsGranted,
                onClick = onOpenPermissions
            )
            HelperPermissionRow(
                icon = Icons.Filled.PhoneInTalk,
                iconBackground = Color(0xFFEDE7F6),
                iconTint = Color(0xFF7B1FA2),
                title = stringResource(R.string.helper_perm_notif_listener),
                description = stringResource(R.string.helper_perm_notif_listener_desc),
                granted = notificationListenerGranted,
                onClick = onOpenPermissions
            )

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenPermissions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HelperPrimaryBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    stringResource(R.string.helper_review_permissions),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun HelperPermissionRow(
    icon: ImageVector,
    iconBackground: Color,
    iconTint: Color,
    title: String,
    description: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HelperIconCircle(icon = icon, background = iconBackground, tint = iconTint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (granted) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF388E3C),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun HelperToggleSettingCard(
    icon: ImageVector,
    iconBackground: Color,
    iconTint: Color,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    HelperSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HelperIconCircle(icon = icon, background = iconBackground, tint = iconTint)
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = MaterialTheme.typography.titleSmall.lineHeight
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = HelperPrimaryBlue,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFFBDBDBD)
                )
            )
        }
    }
}

@Composable
private fun HelperSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        shape = HelperCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        content()
    }
}

@Composable
private fun HelperIconCircle(
    icon: ImageVector,
    background: Color,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
