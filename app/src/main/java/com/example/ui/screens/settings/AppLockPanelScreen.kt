package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LockType
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.screens.LockFlowPurpose
import com.example.ui.screens.LockSetupDialog
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState

@Composable
fun AppLockPanelScreen(
    state: AdminUiState,
    onVerifyCurrentLock: (String) -> Boolean,
    onValidateNewLock: (LockType, String) -> String?,
    onEnableOrChangeLock: (LockType, String) -> Unit,
    onDisableLock: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeLockFlow by remember { mutableStateOf<LockFlowPurpose?>(null) }
    var preselectedLockType by remember(state.lockSettings.lockType) { mutableStateOf(state.lockSettings.lockType) }
    val lock = state.lockSettings

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("app_lock_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioCard(borderColor = if (lock.isEnabled) StudioSuccess.copy(alpha = 0.45f) else StudioBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(if (lock.isEnabled) StudioAccentSoft else StudioSubtle, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Shield,
                                contentDescription = null,
                                tint = if (lock.isEnabled) StudioAccent else StudioInkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("In-App Security Lock", style = MaterialTheme.typography.titleMedium, color = StudioInk)
                            Text(
                                text = if (lock.isEnabled) "Active · ${lock.lockType.displayName}" else "Disabled — dashboard opens directly",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (lock.isEnabled) StudioSuccess else StudioInkMuted
                            )
                        }
                    }

                    Switch(
                        checked = lock.isEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                preselectedLockType = lock.lockType
                                activeLockFlow = LockFlowPurpose.ENABLE
                            } else {
                                activeLockFlow = LockFlowPurpose.DISABLE
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioSurface,
                            checkedTrackColor = StudioSuccess,
                            uncheckedThumbColor = StudioSurface,
                            uncheckedTrackColor = StudioBorder
                        ),
                        modifier = Modifier.testTag("app_lock_master_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Lock Type", style = MaterialTheme.typography.labelMedium, color = StudioInkMuted)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockType.entries.forEach { type ->
                        val selected = if (lock.isEnabled) lock.lockType == type else preselectedLockType == type
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) StudioInk else StudioSurface,
                            border = BorderStroke(1.dp, if (selected) StudioInk else StudioBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    preselectedLockType = type
                                    activeLockFlow = if (lock.isEnabled) LockFlowPurpose.CHANGE else LockFlowPurpose.ENABLE
                                }
                                .testTag("settings_lock_mode_${type.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    type.shortName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) StudioSurface else StudioInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSubtle, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "STORED CREDENTIAL (NEVER PLAINTEXT)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                            color = StudioInkMuted
                        )
                        Text(
                            text = if (lock.hasCredential) "sha256: ${lock.hashFingerprint}" else "No hash stored yet",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.SemiBold),
                            color = StudioInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = if (lock.isEnabled) "ARMED" else "OFF",
                        tone = if (lock.isEnabled) PillTone.SUCCESS else PillTone.NEUTRAL,
                        showDot = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (lock.isEnabled) {
                        SecondaryStudioButton(
                            text = "Change Lock",
                            onClick = { preselectedLockType = lock.lockType; activeLockFlow = LockFlowPurpose.CHANGE },
                            modifier = Modifier.weight(1f).testTag("change_lock_button")
                        )
                        PrimaryStudioButton(
                            text = "Lock Now",
                            onClick = onLockNow,
                            containerColor = StudioDanger,
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("settings_lock_now_button")
                        )
                    } else {
                        PrimaryStudioButton(
                            text = "Set Up ${preselectedLockType.displayName}",
                            onClick = { activeLockFlow = LockFlowPurpose.ENABLE },
                            modifier = Modifier.fillMaxWidth().testTag("setup_lock_button")
                        )
                    }
                }
            }
        }

        item {
            StudioCard {
                Text("Protection Details", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Salted SHA-256 hash stored locally with random 16-byte salt.\n" +
                        "• Excluded from Android cloud backups.\n" +
                        "• 5 consecutive wrong attempts trigger a 30-second cooldown timer.\n" +
                        "• Changing or turning off requires verifying your current secret.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioInkMuted
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    val purpose = activeLockFlow
    if (purpose != null) {
        LockSetupDialog(
            purpose = purpose,
            currentLockType = state.lockSettings.lockType,
            preselectedType = preselectedLockType,
            requireCurrentVerification = state.lockSettings.isEnabled && (purpose == LockFlowPurpose.CHANGE || purpose == LockFlowPurpose.DISABLE),
            onVerifyCurrent = onVerifyCurrentLock,
            onValidateNew = onValidateNewLock,
            onCompleteSave = { type, secret -> onEnableOrChangeLock(type, secret); activeLockFlow = null },
            onCompleteDisable = { onDisableLock(); activeLockFlow = null },
            onDismiss = { activeLockFlow = null }
        )
    }
}
