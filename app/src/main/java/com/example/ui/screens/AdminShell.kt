package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdminTab
import com.example.model.ConnectionState
import com.example.model.SettingsSubPage
import com.example.ui.screens.settings.themeModeIcon
import com.example.ui.theme.ThemeMode
import com.example.ui.components.AppBrandMark
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState
import com.example.viewmodel.AdminViewModel

@Composable
fun AdminShell(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    if (state.isAppLocked && state.lockSettings.isEnabled && state.lockSettings.hasCredential) {
        LockScreen(
            lockType = state.lockSettings.lockType,
            error = state.lockError,
            cooldownSeconds = state.remainingCooldownSeconds,
            themeMode = state.themeMode,
            onCycleTheme = { viewModel.cycleThemeMode() },
            onUnlockAttempt = { viewModel.attemptUnlock(it) },
            onClearError = { viewModel.clearLockError() }
        )
        return
    }

    val onSettingsSubPage = state.selectedTab == AdminTab.SETTINGS && state.settingsSubPage != SettingsSubPage.HUB
    BackHandler(enabled = onSettingsSubPage) {
        viewModel.backToSettingsHub()
    }
    BackHandler(enabled = !onSettingsSubPage && state.selectedTab != AdminTab.OVERVIEW) {
        viewModel.selectTab(AdminTab.OVERVIEW)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.toastMessage) {
        val message = state.toastMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeToast()
        }
    }

    val topBadgeText = when {
        state.supabaseState == ConnectionState.CONNECTED && state.r2State == ConnectionState.CONNECTED -> "LIVE"
        state.supabaseState == ConnectionState.CONNECTED || state.r2State == ConnectionState.CONNECTED -> "PARTIAL"
        else -> "OFFLINE"
    }
    val topBadgeTone = when (topBadgeText) {
        "LIVE" -> PillTone.SUCCESS
        "PARTIAL" -> PillTone.AMBER
        else -> PillTone.NEUTRAL
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(StudioBg)) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = StudioBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = StudioInk,
                        contentColor = StudioSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            },
            topBar = {
                AdminTopBar(
                    badgeText = topBadgeText,
                    badgeTone = topBadgeTone,
                    themeMode = state.themeMode,
                    isLockEnabled = state.lockSettings.isEnabled,
                    onCycleTheme = { viewModel.cycleThemeMode() },
                    onLockNow = { viewModel.lockNow() }
                )
            },
            bottomBar = {
                if (!isWide) {
                    AdminBottomNav(state.selectedTab) { viewModel.selectTab(it) }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (isWide) {
                    AdminSidebar(
                        selectedTab = state.selectedTab,
                        activeTemplatesCount = state.activeTemplatesCount,
                        onSelectTab = { viewModel.selectTab(it) }
                    )
                    VerticalDivider(color = StudioBorder)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.selectedTab) {
                        AdminTab.OVERVIEW -> OverviewScreen(
                            state = state,
                            onOpenSettingsSubPage = { viewModel.openSettingsSubPage(it) },
                            onToggleMaintenance = { viewModel.toggleMaintenanceMode(it) },
                            onMaintenanceMessageChange = { viewModel.updateMaintenanceDraftMessage(it) },
                            onSaveMaintenanceMessage = { viewModel.saveMaintenanceMessage() },
                            onRolloutDraftChange = { viewModel.updateRolloutDraft(it) },
                            onSaveRolloutConfig = { viewModel.saveRolloutConfig() }
                        )
                        AdminTab.TEMPLATES -> TemplatesScreen(
                            state = state,
                            onSelectCategory = { viewModel.selectCategoryFilter(it) },
                            onToggleNeedsSeoOnly = { viewModel.toggleNeedsSeoFilter() },
                            onSearchChange = { viewModel.updateTemplateSearch(it) },
                            onAddClick = { viewModel.openAddTemplateSheet() },
                            onEditClick = { viewModel.openEditTemplateSheet(it) },
                            onRollbackClick = { id -> viewModel.rollbackTemplate(id) },
                            onToggleActive = { id, active -> viewModel.toggleTemplateActive(id, active) },
                            onOpenSettingsSubPage = { viewModel.openSettingsSubPage(it) }
                        )
                        AdminTab.USAGE -> UsageScreen(
                            state = state,
                            onSearchChange = { viewModel.updateUsageSearch(it) },
                            onOpenSettingsSubPage = { viewModel.openSettingsSubPage(it) }
                        )
                        AdminTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onOpenSubPage = { viewModel.openSettingsSubPage(it) },
                            onBackToHub = { viewModel.backToSettingsHub() },
                            onSupabaseConfigChange = { viewModel.updateSupabaseConfig(it) },
                            onTestSupabaseConnection = { viewModel.testSupabaseConnection() },
                            onLoadSqlTemplate = { sql, title -> viewModel.loadSqlTemplate(sql, title) },
                            onSqlDraftChange = { viewModel.updateSqlDraft(it) },
                            onRequestRunSql = { viewModel.requestRunSql() },
                            onConfirmDangerousSql = { viewModel.confirmDangerousSql() },
                            onDismissDangerModal = { viewModel.dismissSqlDangerModal() },
                            onR2ConfigChange = { viewModel.updateR2Config(it) },
                            onTestR2Connection = { viewModel.testR2Connection() },
                            onRunTempCleanupNow = { viewModel.runTempCleanupNow() },
                            onAiKeysChange = { viewModel.updateAiKeysConfig(it) },
                            onSaveAiKeysNotice = { viewModel.saveAiKeysNotice() },
                            onTestAiSlot = { slotId, label, value, isEndpointUrl ->
                                viewModel.testAiSlot(slotId, label, value, isEndpointUrl)
                            },
                            onUpdateModelRate = { id, fn -> viewModel.updateModelRate(id, fn) },
                            onPaymentConfigChange = { viewModel.updatePaymentGatewayConfig(it) },
                            onTestPaymentGateway = { viewModel.testPaymentGateway() },
                            onUserSearchChange = { viewModel.updateUserSearch(it) },
                            onSelectUserForSheet = { viewModel.selectUserForSheet(it) },
                            onAssignPrivateDiscount = { uid, type, valStr, exp, maxUses, msg ->
                                viewModel.assignPrivateDiscount(uid, type, valStr, exp, maxUses, msg)
                            },
                            onRevokePrivateDiscount = { viewModel.revokePrivateDiscount(it) },
                            onSelectThemeMode = { viewModel.setThemeMode(it) },
                            onVerifyCurrentLock = { viewModel.verifyCurrentLockSecret(it) },
                            onValidateNewLock = { type, secret -> viewModel.validateNewLockSecret(type, secret) },
                            onEnableOrChangeLock = { type, secret -> viewModel.enableOrChangeLock(type, secret) },
                            onDisableLock = { viewModel.disableLock() },
                            onLockNow = { viewModel.lockNow() },
                            onToast = { viewModel.showToast(it) }
                        )
                    }
                }
            }
        }
    }

    val editing = state.editingTemplate
    if (state.isTemplateSheetOpen && editing != null) {
        val isExisting = state.templates.any { it.id == editing.id }
        TemplateEditorSheet(
            initialTemplate = editing,
            isExisting = isExisting,
            r2Config = state.r2Config,
            modelRates = state.modelRates,
            aiKeysConfig = state.aiKeysConfig,
            remainingQuotaMb = state.remainingTemplateQuotaMb,
            onDismiss = { viewModel.closeTemplateSheet() },
            onSave = { viewModel.saveTemplate(it) },
            onPublish = { viewModel.publishTemplateVersion(it) },
            onRollback = { id, snap -> viewModel.rollbackTemplate(id, snap) },
            onOpenR2Settings = { viewModel.openSettingsSubPage(SettingsSubPage.R2_WORKER) },
            onCopiedToast = { viewModel.showToast(it) }
        )
    }
}

@Composable
private fun AdminTopBar(
    badgeText: String,
    badgeTone: PillTone,
    themeMode: ThemeMode,
    isLockEnabled: Boolean,
    onCycleTheme: () -> Unit,
    onLockNow: () -> Unit
) {
    Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AppBrandMark(sizeDp = 34)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "ReelCraft Admin",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(text = badgeText, tone = badgeTone)
                        }
                        Text(
                            "CONTROL PANEL · ISOLATED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                            color = StudioInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact Theme Cycle Button (Light / Dark / Night)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioSubtle,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCycleTheme)
                        .testTag("header_theme_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = themeModeIcon(themeMode),
                            contentDescription = "Theme: ${themeMode.label}. Tap to cycle.",
                            tint = StudioAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isLockEnabled) StudioAccentSoft else StudioSubtle,
                    border = BorderStroke(1.dp, if (isLockEnabled) StudioAccent.copy(alpha = 0.35f) else StudioBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onLockNow() }
                        .testTag("header_lock_now_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "Lock Now",
                            tint = if (isLockEnabled) StudioAccent else StudioInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Lock",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isLockEnabled) StudioAccent else StudioInk,
                            maxLines = 1
                        )
                    }
                }
            }
            HorizontalDivider(color = StudioBorder)
        }
    }
}

@Composable
private fun AdminBottomNav(selectedTab: AdminTab, onSelectTab: (AdminTab) -> Unit) {
    Column {
        HorizontalDivider(color = StudioBorder)
        NavigationBar(containerColor = StudioSurface, windowInsets = WindowInsets.navigationBars, tonalElevation = 0.dp) {
            AdminTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label, modifier = Modifier.size(22.dp)) },
                    label = {
                        Text(
                            text = tab.shortLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioAccent,
                        selectedTextColor = StudioAccent,
                        indicatorColor = StudioAccentSoft,
                        unselectedIconColor = StudioInkMuted,
                        unselectedTextColor = StudioInkMuted
                    ),
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun AdminSidebar(
    selectedTab: AdminTab,
    activeTemplatesCount: Int?,
    onSelectTab: (AdminTab) -> Unit
) {
    Column(
        modifier = Modifier
            .width(220.dp)
            .fillMaxHeight()
            .background(StudioSurface)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            "NAVIGATION",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
            color = StudioInkMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
        AdminTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) StudioAccentSoft else StudioSurface,
                border = if (selected) BorderStroke(1.dp, StudioAccent.copy(alpha = 0.25f)) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(tab) }
                    .testTag("sidebar_tab_${tab.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        tabIcon(tab, selected),
                        contentDescription = tab.label,
                        tint = if (selected) StudioAccent else StudioInkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        tab.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) StudioAccent else StudioInk,
                        modifier = Modifier.weight(1f)
                    )
                    if (tab == AdminTab.TEMPLATES) {
                        StatusPill(
                            text = activeTemplatesCount?.toString() ?: "—",
                            tone = if (selected) PillTone.ACCENT else PillTone.NEUTRAL
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Column(modifier = Modifier.fillMaxWidth().background(StudioSubtle, RoundedCornerShape(10.dp)).padding(10.dp)) {
            Text("ISOLATED ADMIN", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono), color = StudioInk)
            Text("Zero service_role keys stored.", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
        }
    }
}

private fun tabIcon(tab: AdminTab, selected: Boolean): ImageVector = when (tab) {
    AdminTab.OVERVIEW -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    AdminTab.TEMPLATES -> if (selected) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary
    AdminTab.USAGE -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
    AdminTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
