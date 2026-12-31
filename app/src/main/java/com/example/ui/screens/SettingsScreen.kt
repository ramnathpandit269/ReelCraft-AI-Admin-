package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiKeysConfig
import com.example.model.ConnectedUserRecord
import com.example.model.ConnectionState
import com.example.model.DiscountType
import com.example.model.LockType
import com.example.model.ModelRateConfig
import com.example.model.PaymentGatewayConfig
import com.example.model.R2WorkerConfig
import com.example.model.SettingsSubPage
import com.example.model.SupabaseConfig
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.screens.settings.AiKeysPanelScreen
import com.example.ui.screens.settings.AppLockPanelScreen
import com.example.ui.screens.settings.AppearancePanelScreen
import com.example.ui.screens.settings.PaymentsPanelScreen
import com.example.ui.screens.settings.R2WorkerPanelScreen
import com.example.ui.screens.settings.RegionInsightsPanelScreen
import com.example.ui.screens.settings.SupabasePanelScreen
import com.example.ui.screens.settings.UsersDiscountsPanelScreen
import com.example.ui.screens.settings.themeModeIcon
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AdminUiState

@Composable
fun SettingsScreen(
    state: AdminUiState,
    onOpenSubPage: (SettingsSubPage) -> Unit,
    onBackToHub: () -> Unit,
    // Supabase Panel
    onSupabaseConfigChange: ((SupabaseConfig) -> SupabaseConfig) -> Unit,
    onTestSupabaseConnection: () -> Unit,
    onLoadSqlTemplate: (String, String) -> Unit,
    onSqlDraftChange: (String) -> Unit,
    onRequestRunSql: () -> Unit,
    onConfirmDangerousSql: () -> Unit,
    onDismissDangerModal: () -> Unit,
    // R2 Worker Panel
    onR2ConfigChange: ((R2WorkerConfig) -> R2WorkerConfig) -> Unit,
    onTestR2Connection: () -> Unit,
    onRunTempCleanupNow: () -> Unit,
    // AI Keys & Token Costs Panel
    onAiKeysChange: ((AiKeysConfig) -> AiKeysConfig) -> Unit,
    onSaveAiKeysNotice: () -> Unit,
    onTestAiSlot: (slotId: String, label: String, value: String, isEndpointUrl: Boolean) -> Unit,
    onUpdateModelRate: (String, (ModelRateConfig) -> ModelRateConfig) -> Unit,
    // Payments & Gateway Panel
    onPaymentConfigChange: ((PaymentGatewayConfig) -> PaymentGatewayConfig) -> Unit,
    onTestPaymentGateway: () -> Unit,
    // Users & Private Discounts Panel
    onUserSearchChange: (String) -> Unit,
    onSelectUserForSheet: (ConnectedUserRecord?) -> Unit,
    onAssignPrivateDiscount: (userId: String, type: DiscountType, valueText: String, expiresAt: String, maxUsesText: String, message: String) -> String?,
    onRevokePrivateDiscount: (String) -> Unit,
    // Appearance
    onSelectThemeMode: (ThemeMode) -> Unit,
    // App Lock Panel
    onVerifyCurrentLock: (String) -> Boolean,
    onValidateNewLock: (LockType, String) -> String?,
    onEnableOrChangeLock: (LockType, String) -> Unit,
    onDisableLock: () -> Unit,
    onLockNow: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.settingsSubPage != SettingsSubPage.HUB) {
        BackHandler { onBackToHub() }
        Column(modifier = modifier.fillMaxSize()) {
            SettingsSubPageHeader(
                title = state.settingsSubPage.title,
                subtitle = state.settingsSubPage.subtitle,
                onBack = onBackToHub
            )
            when (state.settingsSubPage) {
                SettingsSubPage.SUPABASE -> SupabasePanelScreen(
                    state = state,
                    onConfigChange = onSupabaseConfigChange,
                    onTestConnection = onTestSupabaseConnection,
                    onLoadSqlTemplate = onLoadSqlTemplate,
                    onSqlDraftChange = onSqlDraftChange,
                    onRequestRunSql = onRequestRunSql,
                    onConfirmDangerousSql = onConfirmDangerousSql,
                    onDismissDangerModal = onDismissDangerModal,
                    onCopiedToast = onToast,
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.R2_WORKER -> R2WorkerPanelScreen(
                    state = state,
                    onConfigChange = onR2ConfigChange,
                    onTestConnection = onTestR2Connection,
                    onRunCleanupNow = onRunTempCleanupNow,
                    onToast = onToast,
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.AI_KEYS -> AiKeysPanelScreen(
                    state = state,
                    onKeysChange = onAiKeysChange,
                    onSaveKeysNotice = onSaveAiKeysNotice,
                    onTestAiSlot = onTestAiSlot,
                    onUpdateModelRate = onUpdateModelRate,
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.PAYMENTS -> PaymentsPanelScreen(
                    state = state,
                    onConfigChange = onPaymentConfigChange,
                    onTestGateway = onTestPaymentGateway,
                    onOpenSupabasePanel = { onOpenSubPage(SettingsSubPage.SUPABASE) },
                    onToast = onToast,
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.USERS_DISCOUNTS -> UsersDiscountsPanelScreen(
                    state = state,
                    onSearchChange = onUserSearchChange,
                    onSelectUser = onSelectUserForSheet,
                    onAssignDiscount = onAssignPrivateDiscount,
                    onRevokeDiscount = onRevokePrivateDiscount,
                    onOpenSupabasePanel = { onOpenSubPage(SettingsSubPage.SUPABASE) },
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.REGION_INSIGHTS -> RegionInsightsPanelScreen(
                    state = state,
                    onOpenSupabasePanel = { onOpenSubPage(SettingsSubPage.SUPABASE) },
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.APPEARANCE -> AppearancePanelScreen(
                    selectedMode = state.themeMode,
                    onSelectMode = onSelectThemeMode,
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.APP_LOCK -> AppLockPanelScreen(
                    state = state,
                    onVerifyCurrentLock = onVerifyCurrentLock,
                    onValidateNewLock = onValidateNewLock,
                    onEnableOrChangeLock = onEnableOrChangeLock,
                    onDisableLock = onDisableLock,
                    onLockNow = onLockNow,
                    modifier = Modifier.weight(1f)
                )
                SettingsSubPage.HUB -> Unit
            }
        }
        return
    }

    // Clean uncluttered Menu Hub
    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("settings_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineSmall, color = StudioInk)
                Text("Select a dedicated module to configure", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
            }
        }

        item {
            SettingsMenuTile(
                title = "Supabase Panel",
                subtitle = "Connection, SchemaContract RLS audit & SQL editor",
                badgeText = state.supabaseState.label,
                badgeTone = state.supabaseState.toPillTone(),
                icon = Icons.Filled.Storage,
                testTag = "settings_menu_supabase",
                onClick = { onOpenSubPage(SettingsSubPage.SUPABASE) }
            )
        }

        item {
            SettingsMenuTile(
                title = "Cloudflare R2 & Worker",
                subtitle = "Worker URL, 5 GB quota bars, 2-hour cron & upload test",
                badgeText = state.r2State.label,
                badgeTone = state.r2State.toPillTone(),
                icon = Icons.Filled.Cloud,
                testTag = "settings_menu_r2",
                onClick = { onOpenSubPage(SettingsSubPage.R2_WORKER) }
            )
        }

        item {
            SettingsMenuTile(
                title = "AI Keys & Token Costs",
                subtitle = "Masked Worker secrets & editable per-model rate table",
                badgeText = state.aiGatewayState.label,
                badgeTone = state.aiGatewayState.toPillTone(),
                icon = Icons.Filled.Key,
                testTag = "settings_menu_ai_keys",
                onClick = { onOpenSubPage(SettingsSubPage.AI_KEYS) }
            )
        }

        item {
            SettingsMenuTile(
                title = "Payments & Gateway",
                subtitle = "Dynamic UPI QR expiry, webhooks & orders ledger",
                badgeText = if (state.paymentGatewayState == ConnectionState.CONNECTED) "READY" else "NOT SET",
                badgeTone = if (state.paymentGatewayState == ConnectionState.CONNECTED) PillTone.SUCCESS else PillTone.NEUTRAL,
                icon = Icons.Filled.Payments,
                testTag = "settings_menu_payments",
                onClick = { onOpenSubPage(SettingsSubPage.PAYMENTS) }
            )
        }

        item {
            val activeDisc = state.privateDiscounts.count { it.isActive }
            SettingsMenuTile(
                title = "Users & Private Discounts",
                subtitle = "Spending summaries & account-only rewards (owner RLS)",
                badgeText = if (state.connectedUsers.isEmpty() && activeDisc == 0) "EMPTY" else "${state.connectedUsers.size} USERS",
                badgeTone = if (state.connectedUsers.isEmpty()) PillTone.NEUTRAL else PillTone.SUCCESS,
                icon = Icons.Filled.People,
                testTag = "settings_menu_users_discounts",
                onClick = { onOpenSubPage(SettingsSubPage.USERS_DISCOUNTS) }
            )
        }

        item {
            SettingsMenuTile(
                title = "Region Insights",
                subtitle = "Coarse Country → State → City counts (zero GPS)",
                badgeText = if (state.regionStats.isEmpty()) "EMPTY" else "${state.regionStats.size} REGIONS",
                badgeTone = if (state.regionStats.isEmpty()) PillTone.NEUTRAL else PillTone.SUCCESS,
                icon = Icons.Filled.Public,
                testTag = "settings_menu_region_insights",
                onClick = { onOpenSubPage(SettingsSubPage.REGION_INSIGHTS) }
            )
        }

        item {
            SettingsMenuTile(
                title = "Appearance",
                subtitle = "${state.themeMode.label} — ${state.themeMode.description}",
                badgeText = state.themeMode.label.uppercase(),
                badgeTone = PillTone.ACCENT,
                icon = themeModeIcon(state.themeMode),
                highlightIcon = true,
                testTag = "settings_menu_appearance",
                onClick = { onOpenSubPage(SettingsSubPage.APPEARANCE) }
            )
        }

        item {
            val armed = state.lockSettings.isEnabled
            SettingsMenuTile(
                title = "App Lock & Security",
                subtitle = if (armed) "Active · ${state.lockSettings.lockType.displayName} (SHA-256 salted)" else "3-mode lock: PIN, Password, or 3×3 Pattern",
                badgeText = if (armed) "ARMED" else "OFF",
                badgeTone = if (armed) PillTone.SUCCESS else PillTone.NEUTRAL,
                icon = Icons.Filled.Shield,
                highlightIcon = armed,
                testTag = "settings_menu_app_lock",
                onClick = { onOpenSubPage(SettingsSubPage.APP_LOCK) }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsSubPageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onBack)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("settings_back_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Settings",
                    tint = StudioAccent,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Back to Settings",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StudioAccent
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = StudioBorder)
        }
    }
}

@Composable
private fun SettingsMenuTile(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeTone: PillTone,
    icon: ImageVector,
    testTag: String,
    highlightIcon: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (highlightIcon) StudioAccentSoft else StudioSubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlightIcon) StudioAccent else StudioInk,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(text = badgeText, tone = badgeTone)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioInkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open $title",
                tint = StudioInkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun ConnectionState.toPillTone(): PillTone = when (this) {
    ConnectionState.CONNECTED -> PillTone.SUCCESS
    ConnectionState.CHECKING -> PillTone.AMBER
    ConnectionState.OFFLINE -> PillTone.DANGER
    ConnectionState.NOT_SET -> PillTone.NEUTRAL
}
