package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppRolloutConfig
import com.example.model.ConnectionState
import com.example.model.SettingsSubPage
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberBorder
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioDangerBorder
import com.example.ui.theme.StudioDangerSoft
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState
import java.util.Locale

@Composable
fun OverviewScreen(
    state: AdminUiState,
    onOpenSettingsSubPage: (SettingsSubPage) -> Unit,
    onToggleMaintenance: (Boolean) -> Unit,
    onMaintenanceMessageChange: (String) -> Unit,
    onSaveMaintenanceMessage: () -> Unit,
    onRolloutDraftChange: ((AppRolloutConfig) -> AppRolloutConfig) -> Unit,
    onSaveRolloutConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("overview_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!state.lockSettings.isEnabled) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioAmberSoft,
                    border = BorderStroke(1.dp, StudioAmberBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenSettingsSubPage(SettingsSubPage.APP_LOCK) }
                        .testTag("enable_lock_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable App Lock in Settings", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                            Text("Protect controls with PIN, Password, or 3×3 Pattern.", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open App Lock", tint = StudioAmber, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Overview", style = MaterialTheme.typography.headlineSmall, color = StudioInk)
                    Text("ReelCraft AI connections, maintenance & rollout", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                }
                StatusPill(
                    text = if (state.maintenance.enabled) "MAINTENANCE" else "READY",
                    tone = if (state.maintenance.enabled) PillTone.DANGER else PillTone.SUCCESS,
                    showDot = true
                )
            }
        }

        // Live Connection Badges (tappable to configure)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 600.dp
                if (wide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ConnectionBadgeCard("Supabase", state.supabaseState, Icons.Filled.Storage, Modifier.weight(1f).testTag("badge_supabase")) {
                            onOpenSettingsSubPage(SettingsSubPage.SUPABASE)
                        }
                        ConnectionBadgeCard("Cloudflare R2", state.r2State, Icons.Filled.Cloud, Modifier.weight(1f).testTag("badge_r2")) {
                            onOpenSettingsSubPage(SettingsSubPage.R2_WORKER)
                        }
                        ConnectionBadgeCard("AI Gateway", state.aiGatewayState, Icons.Filled.SmartToy, Modifier.weight(1f).testTag("badge_ai")) {
                            onOpenSettingsSubPage(SettingsSubPage.AI_KEYS)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConnectionBadgeCard("Supabase", state.supabaseState, Icons.Filled.Storage, Modifier.fillMaxWidth().testTag("badge_supabase")) {
                            onOpenSettingsSubPage(SettingsSubPage.SUPABASE)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ConnectionBadgeCard("Cloudflare R2", state.r2State, Icons.Filled.Cloud, Modifier.weight(1f).testTag("badge_r2")) {
                                onOpenSettingsSubPage(SettingsSubPage.R2_WORKER)
                            }
                            ConnectionBadgeCard("AI Gateway", state.aiGatewayState, Icons.Filled.SmartToy, Modifier.weight(1f).testTag("badge_ai")) {
                                onOpenSettingsSubPage(SettingsSubPage.AI_KEYS)
                            }
                        }
                    }
                }
            }
        }

        // Quick Count Cards (strictly "—" until connected)
        item {
            val r2Connected = state.r2State == ConnectionState.CONNECTED
            val tempRatio = if (r2Connected && state.storage.tempUploadsCapGb > 0) {
                (state.storage.tempUploadsGb / state.storage.tempUploadsCapGb).toFloat().coerceIn(0f, 1f)
            } else null
            val packRatio = if (r2Connected && state.storage.templatePacksCapGb > 0) {
                (state.storage.templatePacksGb / state.storage.templatePacksCapGb).toFloat().coerceIn(0f, 1f)
            } else null

            val activeTemplatesText = state.activeTemplatesCount?.toString() ?: "—"
            val activeSubtitle = if (state.templates.isEmpty() && state.supabaseState != ConnectionState.CONNECTED) {
                "Not connected yet"
            } else {
                "${state.templates.size} total packs"
            }

            val tempValue = if (r2Connected) String.format(Locale.US, "%.2f GB", state.storage.tempUploadsGb) else "—"
            val packValue = if (r2Connected) String.format(Locale.US, "%.2f GB", state.storage.templatePacksGb) else "—"
            val tempCapStr = "/ ${String.format(Locale.US, "%.0f", state.r2Config.tempQuotaGb)} GB quota"
            val packCapStr = "/ ${String.format(Locale.US, "%.0f", state.r2Config.templateQuotaGb)} GB quota"
            val usersValue = state.totalConnectedUsers?.toString() ?: "—"

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 720.dp
                if (wide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OverviewKpiCard("Active Templates", activeTemplatesText, activeSubtitle, Icons.Filled.VideoLibrary, StudioInk, Modifier.weight(1f))
                        OverviewKpiCard("Temp Uploads", tempValue, tempCapStr, Icons.Filled.CloudUpload, StudioAccent, Modifier.weight(1f), tempRatio)
                        OverviewKpiCard("Template Packs", packValue, packCapStr, Icons.Filled.FolderZip, StudioInk, Modifier.weight(1f), packRatio)
                        OverviewKpiCard("Connected Users", usersValue, if (state.totalConnectedUsers == null) "Connect Supabase" else "Active profiles", Icons.Filled.People, StudioSuccess, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OverviewKpiCard("Active Templates", activeTemplatesText, activeSubtitle, Icons.Filled.VideoLibrary, StudioInk, Modifier.weight(1f))
                            OverviewKpiCard("Connected Users", usersValue, if (state.totalConnectedUsers == null) "Connect Supabase" else "Active profiles", Icons.Filled.People, StudioSuccess, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OverviewKpiCard("Temp Uploads", tempValue, tempCapStr, Icons.Filled.CloudUpload, StudioAccent, Modifier.weight(1f), tempRatio)
                            OverviewKpiCard("Template Packs", packValue, packCapStr, Icons.Filled.FolderZip, StudioInk, Modifier.weight(1f), packRatio)
                        }
                    }
                }
            }
        }

        // Global Maintenance Mode Toggle Card
        item {
            val fieldColors = studioFieldColors()
            StudioCard(borderColor = if (state.maintenance.enabled) StudioDangerBorder else StudioBorder) {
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (state.maintenance.enabled) StudioDangerSoft else StudioSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (state.maintenance.enabled) StudioDanger else StudioInkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode", style = MaterialTheme.typography.titleMedium, color = StudioInk)
                            Text(
                                text = if (state.maintenance.enabled) "Customer renders paused" else "Normal operations",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.maintenance.enabled) StudioDanger else StudioInkMuted
                            )
                        }
                    }
                    Switch(
                        checked = state.maintenance.enabled,
                        onCheckedChange = onToggleMaintenance,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioSurface,
                            checkedTrackColor = StudioDanger,
                            uncheckedThumbColor = StudioSurface,
                            uncheckedTrackColor = StudioBorder
                        ),
                        modifier = Modifier.testTag("maintenance_mode_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.maintenanceDraftMessage,
                    onValueChange = onMaintenanceMessageChange,
                    label = { Text("Customer App Banner Message") },
                    placeholder = { Text("e.g. Scheduled upgrade — back in 20 minutes.") },
                    minLines = 2,
                    maxLines = 4,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("maintenance_message_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.supabaseState == ConnectionState.CONNECTED) "Ready to sync to app_config" else "Local draft until Supabase connected",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                        color = StudioInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    SecondaryStudioButton(
                        text = "Save",
                        onClick = onSaveMaintenanceMessage,
                        modifier = Modifier.testTag("save_maintenance_message_button")
                    )
                }
            }
        }

        // App Version Rollout Card
        item {
            val rollout = state.rolloutDraft
            val fieldColors = studioFieldColors()
            StudioCard {
                StudioSectionHeader(
                    title = "App Version Rollout",
                    subtitle = "Control updates for the ReelCraft Customer APK",
                    trailing = {
                        StatusPill(
                            text = "${rollout.rolloutPercent}%",
                            tone = if (rollout.forceUpdate) PillTone.DANGER else PillTone.ACCENT
                        )
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = rollout.latestAndroidVersion,
                        onValueChange = { v -> onRolloutDraftChange { it.copy(latestAndroidVersion = v) } },
                        label = { Text("Latest Version") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).testTag("rollout_latest_version_input")
                    )
                    OutlinedTextField(
                        value = rollout.minRequiredVersion,
                        onValueChange = { v -> onRolloutDraftChange { it.copy(minRequiredVersion = v) } },
                        label = { Text("Min Required") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).testTag("rollout_min_version_input")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (rollout.forceUpdate) StudioDangerSoft else StudioSubtle)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = if (rollout.forceUpdate) StudioDanger else StudioInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text("Force Update", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                            Text(
                                text = if (rollout.forceUpdate) "Blocks versions below v${rollout.minRequiredVersion}" else "Optional soft update prompt",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (rollout.forceUpdate) StudioDanger else StudioInkMuted
                            )
                        }
                    }
                    Switch(
                        checked = rollout.forceUpdate,
                        onCheckedChange = { checked -> onRolloutDraftChange { it.copy(forceUpdate = checked) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioSurface,
                            checkedTrackColor = StudioDanger,
                            uncheckedThumbColor = StudioSurface,
                            uncheckedTrackColor = StudioBorder
                        ),
                        modifier = Modifier.testTag("force_update_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = rollout.updateMessage,
                    onValueChange = { v -> onRolloutDraftChange { it.copy(updateMessage = v) } },
                    label = { Text("Update Note") },
                    placeholder = { Text("Describe what changed in this release…") },
                    minLines = 2,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Rollout Percentage", style = MaterialTheme.typography.labelLarge, color = StudioInk)
                    Text(
                        "${rollout.rolloutPercent}%",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                        color = StudioAccent
                    )
                }
                Slider(
                    value = rollout.rolloutPercent.toFloat(),
                    onValueChange = { v -> onRolloutDraftChange { it.copy(rolloutPercent = v.toInt()) } },
                    valueRange = 10f..100f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = StudioAccent,
                        activeTrackColor = StudioAccent,
                        inactiveTrackColor = StudioBorder
                    ),
                    modifier = Modifier.testTag("rollout_slider")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 50, 100).forEach { pct ->
                        val selected = rollout.rolloutPercent == pct
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) StudioAccentSoft else StudioSurface,
                            border = BorderStroke(1.dp, if (selected) StudioAccent else StudioBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { onRolloutDraftChange { it.copy(rolloutPercent = pct) } }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Text(
                                    "$pct%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                                    color = if (selected) StudioAccent else StudioInk
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                PrimaryStudioButton(
                    text = "Save Rollout Config",
                    onClick = onSaveRolloutConfig,
                    modifier = Modifier.fillMaxWidth().testTag("save_rollout_button")
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ConnectionBadgeCard(
    title: String,
    state: ConnectionState,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tone = when (state) {
        ConnectionState.CONNECTED -> PillTone.SUCCESS
        ConnectionState.CHECKING -> PillTone.AMBER
        ConnectionState.OFFLINE -> PillTone.DANGER
        ConnectionState.NOT_SET -> PillTone.NEUTRAL
    }
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = state.label,
                tone = tone,
                showDot = state == ConnectionState.CONNECTED || state == ConnectionState.OFFLINE
            )
        }
    }
}

@Composable
private fun OverviewKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    progress: Float? = null
) {
    StudioCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = StudioInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape).background(StudioSubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = StudioMono,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            color = StudioInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = StudioInkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (progress != null) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = accentColor,
                trackColor = StudioSubtle,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
            )
        }
    }
}
