package com.autorecorder.app.ui.permissions

import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.autorecorder.app.R

private val PermPrimaryBlue = Color(0xFF2196F3)
private val PermCardShape = RoundedCornerShape(16.dp)

@Composable
internal fun HelperPermissionsContent(
    items: List<PermItem>,
    allRuntimeGranted: Boolean,
    onGrantAll: () -> Unit,
    onGrantRuntime: (String) -> Unit,
    onOpenSpecialAccess: (Intent) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.helper_permissions_screen_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.helper_permissions_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HelperGrantAllCard(
                allRuntimeGranted = allRuntimeGranted,
                onGrantAll = onGrantAll
            )

            Text(
                stringResource(R.string.helper_grant_all_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )

            items.forEach { item ->
                HelperPermissionItemCard(
                    item = item,
                    onGrantRuntime = onGrantRuntime,
                    onOpenSpecialAccess = onOpenSpecialAccess
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HelperGrantAllCard(
    allRuntimeGranted: Boolean,
    onGrantAll: () -> Unit
) {
    val bg = if (allRuntimeGranted) Color(0xFFE8F5E9) else Color(0xFFE8F4FD)
    val accent = if (allRuntimeGranted) Color(0xFF388E3C) else PermPrimaryBlue

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!allRuntimeGranted) Modifier.clickable(onClick = onGrantAll) else Modifier),
        shape = PermCardShape,
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (allRuntimeGranted) Icons.Filled.CheckCircle else Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (allRuntimeGranted) {
                        stringResource(R.string.helper_grant_all_done)
                    } else {
                        stringResource(R.string.helper_grant_all_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    stringResource(R.string.helper_grant_all_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!allRuntimeGranted) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HelperPermissionItemCard(
    item: PermItem,
    onGrantRuntime: (String) -> Unit,
    onOpenSpecialAccess: (Intent) -> Unit
) {
    val iconStyle = helperIconStyle(item.title)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = PermCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconStyle.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    iconStyle.icon,
                    contentDescription = null,
                    tint = iconStyle.tint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    item.why,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3
                )
            }

            Icon(
                if (item.granted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (item.granted) Color(0xFF388E3C) else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )

            if (!item.granted) {
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        when (val kind = item.kind) {
                            is PermKind.Runtime -> onGrantRuntime(kind.permission)
                            is PermKind.SpecialAccess -> onOpenSpecialAccess(kind.settingsIntent())
                        }
                    },
                    modifier = Modifier.height(34.dp),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = ButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PermPrimaryBlue)
                ) {
                    Text(
                        stringResource(R.string.helper_grant_button),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

private data class HelperIconStyle(
    val icon: ImageVector,
    val background: Color,
    val tint: Color
)

private fun helperIconStyle(title: String): HelperIconStyle = when (title) {
    "Microphone" -> HelperIconStyle(Icons.Filled.Mic, Color(0xFFE8F5E9), Color(0xFF388E3C))
    "Notifications" -> HelperIconStyle(Icons.Filled.Notifications, Color(0xFFE3F2FD), Color(0xFF1976D2))
    "Notification access" -> HelperIconStyle(Icons.Filled.PhoneInTalk, Color(0xFFEDE7F6), Color(0xFF7B1FA2))
    "Accessibility (optional)" -> HelperIconStyle(Icons.Filled.Accessibility, Color(0xFFF3E5F5), Color(0xFF8E24AA))
    "Ignore battery optimization" -> HelperIconStyle(Icons.Filled.BatteryFull, Color(0xFFFFF8E1), Color(0xFFF9A825))
    else -> HelperIconStyle(Icons.Filled.VerifiedUser, Color(0xFFECEFF1), Color(0xFF607D8B))
}
