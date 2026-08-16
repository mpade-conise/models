package com.example.engine.permission

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberDarkCard
import com.example.ui.theme.CyberDarkCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberDarkSurfaceVariant
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.rememberMultiplePermissionsState

/**
 * Accompanist-powered permissions orchestrator composable.
 * Manages system permissions requests, explains rationales, and handles UI status updates.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun KoniPermissionOrchestrator(
    onAllPermissionsGranted: () -> Unit = {},
    onAudioPermissionGranted: () -> Unit = {},
    showRationaleDialogOnStart: Boolean = false
) {
    val context = LocalContext.current
    val allRequiredPermissions = remember { PermissionManager.getAllRequiredPermissions() }

    val multiplePermissionsState = rememberMultiplePermissionsState(
        permissions = allRequiredPermissions
    ) { permissionsResultMap ->
        val isAudioGranted = permissionsResultMap[android.Manifest.permission.RECORD_AUDIO] == true
        if (isAudioGranted) {
            onAudioPermissionGranted()
        }
        val allGranted = permissionsResultMap.values.all { it }
        if (allGranted) {
            onAllPermissionsGranted()
        }
    }

    var showRationaleDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!multiplePermissionsState.allPermissionsGranted) {
            multiplePermissionsState.launchMultiplePermissionRequest()
        }
    }

    // Check if rationale should be shown
    if (multiplePermissionsState.shouldShowRationale && showRationaleDialogOnStart) {
        showRationaleDialog = true
    }

    if (showRationaleDialog) {
        PermissionRationaleModal(
            permissionsState = multiplePermissionsState,
            onDismiss = { showRationaleDialog = false },
            onGrantClick = {
                showRationaleDialog = false
                multiplePermissionsState.launchMultiplePermissionRequest()
            },
            onOpenSettingsClick = {
                showRationaleDialog = false
                PermissionManager.openAppSettings(context)
            }
        )
    }
}

/**
 * Permission Rationale Dialog styled in cyber theme.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionRationaleModal(
    permissionsState: MultiplePermissionsState,
    onDismiss: () -> Unit,
    onGrantClick: () -> Unit,
    onOpenSettingsClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberDarkSurface,
        titleContentColor = NeonCyan,
        textContentColor = TextPrimary,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(20.dp))
            .testTag("permission_rationale_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "Security & Permissions",
                tint = NeonCyan,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                "System Permissions Required",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Koni is an integrated AI voice & device assistant. To perform calls, texts, calendar scheduling, and voice listening, granting system permissions is recommended.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                PermissionGroup.values().forEach { group ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(group.iconEmoji, fontSize = 16.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(group.rationale, color = TextMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("grant_permissions_button")
            ) {
                Text("Grant Permissions", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onOpenSettingsClick,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("open_settings_button")
            ) {
                Text("App Settings", fontSize = 12.sp)
            }
        }
    )
}

/**
 * Interactive Permission Group Card for the Settings / Labs screen.
 * Displays real-time permission status and triggers Accompanist permission requests.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionGroupControlCard(
    group: PermissionGroup,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val groupPermissions = remember(group) { group.getManifestPermissions() }
    val groupPermissionsState = rememberMultiplePermissionsState(
        permissions = groupPermissions
    )

    val isGranted = groupPermissionsState.allPermissionsGranted || PermissionManager.isGroupGranted(context, group)

    Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isGranted) CyberDarkCardBorder else NeonAmber.copy(alpha = 0.5f),
                RoundedCornerShape(14.dp)
            )
            .testTag("permission_card_${group.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (isGranted) NeonGreen.copy(alpha = 0.15f) else NeonAmber.copy(alpha = 0.15f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = group.iconVector,
                    contentDescription = group.title,
                    tint = if (isGranted) NeonGreen else NeonAmber,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        group.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isGranted) {
                        Text("ACTIVE", color = NeonGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    group.description,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }

            if (isGranted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Granted",
                    tint = NeonGreen,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Button(
                    onClick = {
                        if (groupPermissionsState.shouldShowRationale) {
                            PermissionManager.openAppSettings(context)
                        } else {
                            groupPermissionsState.launchMultiplePermissionRequest()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (group.isCriticalForVoice) NeonCyan else ElectricBlue,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("request_btn_${group.name.lowercase()}")
                ) {
                    Text(
                        if (groupPermissionsState.shouldShowRationale) "Settings" else "Grant",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
