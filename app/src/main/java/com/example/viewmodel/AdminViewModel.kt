package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.SchemaContract
import com.example.model.AdminTab
import com.example.model.AiKeysConfig
import com.example.model.AiSlotStatus
import com.example.model.AppRolloutConfig
import com.example.model.ConnectedUserRecord
import com.example.model.ConnectionState
import com.example.model.DiscountType
import com.example.model.LockSettingsState
import com.example.model.LockType
import com.example.model.MaintenanceConfig
import com.example.model.PaymentGatewayConfig
import com.example.model.PaymentLedgerEntry
import com.example.model.PrivateDiscount
import com.example.model.ReelTemplate
import com.example.model.RegionStatRow
import com.example.model.SettingsSubPage
import com.example.model.SlotType
import com.example.model.SqlDangerWarning
import com.example.model.SqlExecutionResult
import com.example.model.SupabaseConfig
import com.example.model.SupabaseStorageStatus
import com.example.model.TableAuditRow
import com.example.model.TemplateCategory
import com.example.model.TemplateSlot
import com.example.model.TemplateVersionSnapshot
import com.example.model.TemplateWorkflowStatus
import com.example.model.TokenUsageEntry
import com.example.model.computeDurationCostBreakdown
import com.example.security.AdminVaultManager
import com.example.security.AdminVaultPayload
import com.example.security.AppLockManager
import com.example.security.ThemePreferences
import com.example.services.AdminApi
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AdminUiState(
    val selectedTab: AdminTab = AdminTab.OVERVIEW,
    val settingsSubPage: SettingsSubPage = SettingsSubPage.HUB,
    val themeMode: ThemeMode = ThemeMode.LIGHT,

    // App Lock (3-mode salted SHA-256)
    val lockSettings: LockSettingsState = LockSettingsState(),
    val isAppLocked: Boolean = false,
    val lockError: String? = null,
    val remainingCooldownSeconds: Int = 0,

    // Persistent Vault Save Badge
    val vaultSavedAtLabel: String? = null,
    val vaultEncrypted: Boolean = false,

    // Connection configs & live badges (no hardcoded secrets)
    val supabaseConfig: SupabaseConfig = SupabaseConfig(),
    val supabaseState: ConnectionState = ConnectionState.NOT_SET,
    val supabaseStatusNote: String = "Not configured",
    val supabaseStorage: SupabaseStorageStatus = SupabaseStorageStatus(usedGb = 0.0, capGb = 1.0),

    val aiKeysConfig: AiKeysConfig = AiKeysConfig(),
    val aiGatewayState: ConnectionState = ConnectionState.NOT_SET,
    val aiSlotStatuses: Map<String, AiSlotStatus> = emptyMap(),

    // Database Audit & SQL Editor (inside Settings -> Supabase)
    val tableAudit: List<TableAuditRow> = AdminApi.initialTableAudit(),
    val totalConnectedUsers: Int? = null,
    val sqlDraft: String = SchemaContract.SQL_TEMPLATES.first().sql,
    val sqlWarning: SqlDangerWarning? = null,
    val sqlPendingDangerModal: SqlDangerWarning? = null,
    val sqlResult: SqlExecutionResult? = null,
    val isRunningSql: Boolean = false,

    // Overview controls
    val maintenance: MaintenanceConfig = MaintenanceConfig(),
    val maintenanceDraftMessage: String = "",
    val rollout: AppRolloutConfig = AppRolloutConfig(),
    val rolloutDraft: AppRolloutConfig = AppRolloutConfig(),

    // Templates (strictly empty until created/synced)
    val templates: List<ReelTemplate> = emptyList(),
    val selectedCategoryFilter: TemplateCategory? = null,
    val showNeedsSeoOnly: Boolean = false,
    val templateSearchQuery: String = "",
    val editingTemplate: ReelTemplate? = null,
    val isTemplateSheetOpen: Boolean = false,

    // Usage Ledger (strictly empty until connected)
    val usageLedger: List<TokenUsageEntry> = emptyList(),
    val usageSearchQuery: String = "",

    // Payments & Gateway (strictly empty ledger until LIVE)
    val paymentGatewayConfig: PaymentGatewayConfig = PaymentGatewayConfig(),
    val paymentGatewayState: ConnectionState = ConnectionState.NOT_SET,
    val paymentGatewayStatusNote: String = "Not Connected",
    val paymentLedger: List<PaymentLedgerEntry> = emptyList(),

    // Users, Spending & Private Discounts (strictly empty until LIVE)
    val connectedUsers: List<ConnectedUserRecord> = emptyList(),
    val userSearchQuery: String = "",
    val selectedUserForSheet: ConnectedUserRecord? = null,
    val privateDiscounts: List<PrivateDiscount> = emptyList(),

    // Coarse Region Insights (strictly empty until LIVE)
    val regionStats: List<RegionStatRow> = emptyList(),

    val toastMessage: String? = null
) {
    val activeTemplatesCount: Int? get() = if (templates.isEmpty() && supabaseState != ConnectionState.CONNECTED) null else templates.count { it.isActive }
    val needsSeoCount: Int get() = templates.count { !it.seo.hasCompleteSeo }
    val tablesCreatedCount: Int? get() = if (supabaseState == ConnectionState.CONNECTED) tableAudit.count { it.rowCount != null } else null
    val rlsProtectedCount: Int? get() = if (supabaseState == ConnectionState.CONNECTED) tableAudit.count { it.rlsEnabled == true } else null
    val remainingStorageMb: Double get() = supabaseStorage.remainingMb
    val estimatedUnitCostFromRates: Double
        get() = computeDurationCostBreakdown(durationSec = 15, aiKeys = aiKeysConfig).actualCostInr
}

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val lockManager = AppLockManager(application.applicationContext)
    private val themePrefs = ThemePreferences(application.applicationContext)
    private val vaultManager = AdminVaultManager(application.applicationContext)
    private var cooldownJob: Job? = null

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        syncCooldownTimer()
    }

    private fun createInitialState(): AdminUiState {
        val lock = lockManager.loadState()
        val savedTheme = themePrefs.loadThemeMode()
        val restored = vaultManager.loadVault(lock)

        val supCfg = restored?.supabaseConfig ?: SupabaseConfig()
        val aiCfg = restored?.aiKeysConfig ?: AiKeysConfig()
        val payCfg = restored?.paymentGatewayConfig ?: PaymentGatewayConfig()
        val savedAt = restored?.savedAtLabel?.takeIf { it.isNotBlank() }

        return AdminUiState(
            themeMode = savedTheme,
            lockSettings = lock,
            isAppLocked = lock.isEnabled && lock.hasCredential,
            vaultSavedAtLabel = savedAt,
            vaultEncrypted = lock.isEnabled && lock.hasCredential && savedAt != null,
            supabaseConfig = supCfg,
            supabaseState = if (supCfg.isConfigured) ConnectionState.OFFLINE else ConnectionState.NOT_SET,
            supabaseStatusNote = if (supCfg.isConfigured) "Saved — tap Test to verify" else "Not configured",
            aiKeysConfig = aiCfg,
            aiGatewayState = if (aiCfg.hasAnyKey) ConnectionState.CONNECTED else ConnectionState.NOT_SET,
            paymentGatewayConfig = payCfg,
            paymentGatewayState = if (payCfg.hasCredentials) ConnectionState.OFFLINE else ConnectionState.NOT_SET,
            paymentGatewayStatusNote = if (payCfg.hasCredentials) "Saved — tap Test to verify" else "Not Connected"
        )
    }

    private fun nowHhMm(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    private fun nowTimeLabel(): String =
        SimpleDateFormat("HH:mm 'IST'", Locale.getDefault()).format(Date())

    // --- Persistent Vault Saving (SharedPreferences + internal JSON file, AES-GCM when App Lock ON) ---
    fun saveVault(sourceLabel: String = "Vault") {
        val current = _uiState.value
        val timestamp = nowHhMm()
        val payload = AdminVaultPayload(
            supabaseConfig = current.supabaseConfig,
            aiKeysConfig = current.aiKeysConfig,
            paymentGatewayConfig = current.paymentGatewayConfig,
            savedAtLabel = timestamp
        )
        val result = vaultManager.saveVault(payload, current.lockSettings)
        val encNote = if (result.encryptedWithAesGcm) " (AES-GCM encrypted)" else ""
        _uiState.update {
            it.copy(
                vaultSavedAtLabel = result.savedAtLabel,
                vaultEncrypted = result.encryptedWithAesGcm,
                toastMessage = "$sourceLabel saved at ${result.savedAtLabel}$encNote."
            )
        }
    }

    private fun rePersistVaultIfPresent(nextLock: LockSettingsState) {
        val current = _uiState.value
        val hasData = current.vaultSavedAtLabel != null ||
            current.supabaseConfig.isConfigured ||
            current.aiKeysConfig.hasAnyKey ||
            current.paymentGatewayConfig.hasCredentials
        if (!hasData) return
        val timestamp = current.vaultSavedAtLabel ?: nowHhMm()
        val payload = AdminVaultPayload(
            supabaseConfig = current.supabaseConfig,
            aiKeysConfig = current.aiKeysConfig,
            paymentGatewayConfig = current.paymentGatewayConfig,
            savedAtLabel = timestamp
        )
        val res = vaultManager.saveVault(payload, nextLock)
        _uiState.update {
            it.copy(vaultSavedAtLabel = res.savedAtLabel, vaultEncrypted = res.encryptedWithAesGcm)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        themePrefs.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun cycleThemeMode() {
        val next = _uiState.value.themeMode.next()
        setThemeMode(next)
        showToast("Theme: ${next.label}")
    }

    // --- Navigation ---
    fun selectTab(tab: AdminTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                settingsSubPage = if (tab == AdminTab.SETTINGS) it.settingsSubPage else SettingsSubPage.HUB
            )
        }
    }

    fun openSettingsSubPage(subPage: SettingsSubPage) {
        _uiState.update {
            it.copy(selectedTab = AdminTab.SETTINGS, settingsSubPage = subPage)
        }
    }

    fun backToSettingsHub() {
        _uiState.update { it.copy(settingsSubPage = SettingsSubPage.HUB) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // --- App Lock ---
    fun lockNow() {
        val current = _uiState.value.lockSettings
        if (current.isEnabled && current.hasCredential) {
            _uiState.update { it.copy(isAppLocked = true, lockError = null) }
            syncCooldownTimer()
        } else {
            _uiState.update {
                it.copy(
                    selectedTab = AdminTab.SETTINGS,
                    settingsSubPage = SettingsSubPage.APP_LOCK,
                    toastMessage = "Enable App Lock first to secure this dashboard."
                )
            }
        }
    }

    fun attemptUnlock(secret: String): Boolean {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        if (state.lockSettings.lockoutUntilMillis > now) {
            val secs = ((state.lockSettings.lockoutUntilMillis - now + 999) / 1000).toInt()
            _uiState.update { it.copy(remainingCooldownSeconds = secs, lockError = "Too many attempts. Wait ${secs}s.") }
            syncCooldownTimer()
            return false
        }
        val ok = lockManager.verifySecret(secret, state.lockSettings)
        return if (ok) {
            val cleared = lockManager.clearFailedAttempts()
            cooldownJob?.cancel()
            _uiState.update { it.copy(lockSettings = cleared, isAppLocked = false, lockError = null, remainingCooldownSeconds = 0) }
            true
        } else {
            val updated = lockManager.recordFailedAttempt(state.lockSettings, now)
            val remaining = if (updated.lockoutUntilMillis > now) ((updated.lockoutUntilMillis - now + 999) / 1000).toInt() else 0
            val attemptsLeft = (AppLockManager.MAX_ATTEMPTS - updated.failedAttempts).coerceAtLeast(0)
            val msg = if (remaining > 0) "5 wrong attempts. Locked for ${remaining}s." else "Incorrect ${state.lockSettings.lockType.shortName}. $attemptsLeft attempt(s) left."
            _uiState.update { it.copy(lockSettings = updated, lockError = msg, remainingCooldownSeconds = remaining) }
            if (remaining > 0) syncCooldownTimer()
            false
        }
    }

    fun clearLockError() {
        _uiState.update { it.copy(lockError = null) }
    }

    fun verifyCurrentLockSecret(secret: String): Boolean =
        lockManager.verifySecret(secret, _uiState.value.lockSettings)

    fun validateNewLockSecret(type: LockType, secret: String): String? =
        lockManager.validateNewSecret(type, secret)

    fun enableOrChangeLock(type: LockType, secret: String): String? {
        val error = lockManager.validateNewSecret(type, secret)
        if (error != null) return error
        val updated = lockManager.saveCredential(type, secret)
        _uiState.update {
            it.copy(
                lockSettings = updated,
                isAppLocked = false,
                lockError = null,
                remainingCooldownSeconds = 0,
                toastMessage = "App Lock set to ${type.displayName} (SHA-256 salted)."
            )
        }
        // Re-encrypt existing vault with AES-GCM under the new lock state
        rePersistVaultIfPresent(updated)
        return null
    }

    fun disableLock() {
        val updated = lockManager.disableLock()
        cooldownJob?.cancel()
        _uiState.update {
            it.copy(lockSettings = updated, isAppLocked = false, lockError = null, remainingCooldownSeconds = 0, toastMessage = "App Lock disabled.")
        }
        rePersistVaultIfPresent(updated)
    }

    private fun syncCooldownTimer() {
        cooldownJob?.cancel()
        val lockoutUntil = _uiState.value.lockSettings.lockoutUntilMillis
        if (lockoutUntil <= System.currentTimeMillis()) {
            if (_uiState.value.remainingCooldownSeconds != 0) _uiState.update { it.copy(remainingCooldownSeconds = 0) }
            return
        }
        cooldownJob = viewModelScope.launch {
            while (true) {
                val leftMs = _uiState.value.lockSettings.lockoutUntilMillis - System.currentTimeMillis()
                if (leftMs <= 0) {
                    val refreshed = lockManager.clearFailedAttempts()
                    _uiState.update { it.copy(lockSettings = refreshed, remainingCooldownSeconds = 0, lockError = null) }
                    break
                }
                _uiState.update { it.copy(remainingCooldownSeconds = ((leftMs + 999) / 1000).toInt()) }
                delay(400)
            }
        }
    }

    // --- Overview Controls ---
    fun toggleMaintenanceMode(enabled: Boolean) {
        val msg = _uiState.value.maintenanceDraftMessage.trim()
        _uiState.update { it.copy(maintenance = MaintenanceConfig(enabled = enabled, message = msg)) }
        showToast(if (enabled) "Maintenance flag ON (local until Supabase connected)." else "Maintenance flag OFF.")
    }

    fun updateMaintenanceDraftMessage(message: String) {
        _uiState.update { it.copy(maintenanceDraftMessage = message) }
    }

    fun saveMaintenanceMessage() {
        val msg = _uiState.value.maintenanceDraftMessage.trim()
        _uiState.update { it.copy(maintenance = it.maintenance.copy(message = msg)) }
        showToast("Maintenance message updated locally.")
    }

    fun updateRolloutDraft(transform: (AppRolloutConfig) -> AppRolloutConfig) {
        _uiState.update { it.copy(rolloutDraft = transform(it.rolloutDraft)) }
    }

    fun saveRolloutConfig() {
        val draft = _uiState.value.rolloutDraft
        _uiState.update { it.copy(rollout = draft) }
        showToast("Rollout v${draft.latestAndroidVersion} (${draft.rolloutPercent}%) saved locally.")
    }

    // --- Settings: Supabase ---
    fun updateSupabaseConfig(transform: (SupabaseConfig) -> SupabaseConfig) {
        _uiState.update { state ->
            val next = transform(state.supabaseConfig)
            state.copy(
                supabaseConfig = next,
                supabaseState = if (next.isConfigured) ConnectionState.OFFLINE else ConnectionState.NOT_SET,
                supabaseStatusNote = if (next.isConfigured) "Ready to save & test" else "Not configured"
            )
        }
    }

    fun testSupabaseConnection() {
        val cfg = _uiState.value.supabaseConfig
        _uiState.update { it.copy(supabaseState = ConnectionState.CHECKING, supabaseStatusNote = "Probing endpoint…") }
        viewModelScope.launch {
            val res = AdminApi.testSupabaseConnection(cfg)
            _uiState.update { it.copy(supabaseState = res.state, supabaseStatusNote = res.message, toastMessage = res.message) }
        }
    }

    fun loadSqlTemplate(sql: String, title: String) {
        _uiState.update { it.copy(sqlDraft = sql, sqlWarning = AdminApi.inspectSqlSafety(sql), toastMessage = "Loaded: $title") }
    }

    fun updateSqlDraft(sql: String) {
        _uiState.update { it.copy(sqlDraft = sql, sqlWarning = null) }
    }

    fun requestRunSql() {
        val sql = _uiState.value.sqlDraft
        if (sql.isBlank()) {
            showToast("SQL editor is empty.")
            return
        }
        val warning = AdminApi.inspectSqlSafety(sql)
        if (warning != null) {
            _uiState.update { it.copy(sqlWarning = warning, sqlPendingDangerModal = warning) }
            return
        }
        executeSql()
    }

    fun confirmDangerousSql() {
        _uiState.update { it.copy(sqlPendingDangerModal = null) }
        executeSql()
    }

    fun dismissSqlDangerModal() {
        _uiState.update { it.copy(sqlPendingDangerModal = null) }
    }

    private fun executeSql() {
        val cfg = _uiState.value.supabaseConfig
        val sql = _uiState.value.sqlDraft
        _uiState.update { it.copy(isRunningSql = true) }
        viewModelScope.launch {
            val res = AdminApi.runAdminSql(cfg, sql)
            _uiState.update { it.copy(isRunningSql = false) }
            res.onSuccess { table ->
                _uiState.update { it.copy(sqlResult = table, toastMessage = "Query executed (${table.executionMs}ms).") }
            }.onFailure { err ->
                showToast(err.message ?: "Connect Admin Worker Endpoint first.")
            }
        }
    }

    // --- Settings: AI Keys & Rates ---
    fun updateAiKeysConfig(transform: (AiKeysConfig) -> AiKeysConfig) {
        _uiState.update { state ->
            val next = transform(state.aiKeysConfig)
            state.copy(
                aiKeysConfig = next,
                aiGatewayState = if (next.hasAnyKey) ConnectionState.CONNECTED else ConnectionState.NOT_SET
            )
        }
    }

    fun testAiSlot(slotId: String, label: String, value: String, isEndpointUrl: Boolean = false) {
        _uiState.update { it.copy(aiSlotStatuses = it.aiSlotStatuses + (slotId to AiSlotStatus.CHECKING)) }
        viewModelScope.launch {
            val res = AdminApi.testAiSlot(label, value, isEndpointUrl)
            val status = if (res.state == ConnectionState.CONNECTED) AiSlotStatus.READY else AiSlotStatus.NOT_CONNECTED
            _uiState.update {
                it.copy(
                    aiSlotStatuses = it.aiSlotStatuses + (slotId to status),
                    toastMessage = res.message
                )
            }
        }
    }

    // --- Templates ---
    fun selectCategoryFilter(category: TemplateCategory?) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun toggleNeedsSeoFilter() {
        _uiState.update { it.copy(showNeedsSeoOnly = !it.showNeedsSeoOnly) }
    }

    fun updateTemplateSearch(query: String) {
        _uiState.update { it.copy(templateSearchQuery = query) }
    }

    fun openAddTemplateSheet() {
        val newId = "tpl_${System.currentTimeMillis() % 100000}"
        val estimatedCost = ((_uiState.value.estimatedUnitCostFromRates * 100).toInt()) / 100.0
        _uiState.update {
            it.copy(
                editingTemplate = ReelTemplate(
                    id = newId,
                    title = "",
                    category = TemplateCategory.CREATOR,
                    priceInr = 0,
                    mrpInr = 0,
                    estimatedApiCostInr = estimatedCost,
                    durationSec = 15,
                    fps = 30,
                    aspectRatios = listOf("9:16"),
                    slots = 0,
                    bpm = 120,
                    audioSearchKeyword = "",
                    igReelUrl = "",
                    videoLanguages = listOf("Hindi", "English"),
                    storageAssetUrl = "",
                    isActive = false,
                    workflowStatus = TemplateWorkflowStatus.DRAFT,
                    versionTag = "v1.0",
                    timelineSlots = listOf(
                        TemplateSlot("slot_1", 0.0, 5.0, SlotType.VIDEO, "User Clip")
                    )
                ),
                isTemplateSheetOpen = true
            )
        }
    }

    fun openEditTemplateSheet(template: ReelTemplate) {
        _uiState.update { it.copy(editingTemplate = template, isTemplateSheetOpen = true) }
    }

    fun closeTemplateSheet() {
        _uiState.update { it.copy(isTemplateSheetOpen = false, editingTemplate = null) }
    }

    fun saveTemplate(template: ReelTemplate) {
        val trimmedTitle = template.title.trim()
        if (trimmedTitle.isEmpty()) {
            showToast("Template title is required.")
            return
        }
        val clean = template.copy(
            title = trimmedTitle,
            slots = template.timelineSlots.size,
            isActive = template.workflowStatus == TemplateWorkflowStatus.LIVE
        )
        _uiState.update { state ->
            val exists = state.templates.any { it.id == clean.id }
            val updated = if (exists) state.templates.map { if (it.id == clean.id) clean else it } else listOf(clean) + state.templates
            state.copy(
                templates = updated,
                isTemplateSheetOpen = false,
                editingTemplate = null,
                toastMessage = "Saved locally (${clean.versionTag}). Connect Supabase to sync."
            )
        }
    }

    fun publishTemplateVersion(template: ReelTemplate) {
        val trimmedTitle = template.title.trim()
        if (trimmedTitle.isEmpty()) {
            showToast("Enter a template title before publishing.")
            return
        }
        val existing = _uiState.value.templates.firstOrNull { it.id == template.id }
        val prevSnap = existing?.toSnapshot(nowTimeLabel(), "Snapshot before ${template.bumpMinorVersion()}")
            ?: template.toSnapshot(nowTimeLabel(), "Initial ${template.versionTag} draft")
        val published = template.copy(
            title = trimmedTitle,
            versionTag = template.bumpMinorVersion(),
            workflowStatus = TemplateWorkflowStatus.LIVE,
            isActive = true,
            versionHistory = listOf(prevSnap) + template.versionHistory.take(9)
        )
        _uiState.update { state ->
            val exists = state.templates.any { it.id == published.id }
            val updated = if (exists) state.templates.map { if (it.id == published.id) published else it } else listOf(published) + state.templates
            state.copy(
                templates = updated,
                editingTemplate = published,
                toastMessage = "Published ${published.versionTag} locally. Connect Supabase to push Live."
            )
        }
    }

    fun rollbackTemplate(templateId: String, targetSnapshot: TemplateVersionSnapshot? = null) {
        val current = _uiState.value.templates.firstOrNull { it.id == templateId } ?: return
        val target = targetSnapshot ?: current.versionHistory.firstOrNull() ?: return
        val reverted = current.copy(
            title = target.titleSnapshot,
            versionTag = target.versionTag,
            workflowStatus = target.status,
            isActive = target.status == TemplateWorkflowStatus.LIVE,
            priceInr = target.priceInr,
            mrpInr = target.mrpInr,
            durationSec = target.durationSecSnapshot,
            bpm = target.bpmSnapshot,
            slots = target.slotsCount,
            timelineSlots = target.slotsSnapshot,
            seo = target.seoSnapshot,
            versionHistory = current.versionHistory.drop(1)
        )
        _uiState.update { state ->
            state.copy(
                templates = state.templates.map { if (it.id == reverted.id) reverted else it },
                editingTemplate = if (state.editingTemplate?.id == reverted.id) reverted else state.editingTemplate,
                toastMessage = "Rolled back ${reverted.title} to ${reverted.versionTag}."
            )
        }
    }

    fun toggleTemplateActive(templateId: String, active: Boolean) {
        _uiState.update { state ->
            state.copy(
                templates = state.templates.map {
                    if (it.id == templateId) it.copy(
                        isActive = active,
                        workflowStatus = if (active) TemplateWorkflowStatus.LIVE else TemplateWorkflowStatus.HIDDEN
                    ) else it
                }
            )
        }
    }

    // --- Usage Ledger ---
    fun updateUsageSearch(query: String) {
        _uiState.update { it.copy(usageSearchQuery = query) }
    }

    // --- Settings: Payments & Gateway ---
    fun updatePaymentGatewayConfig(transform: (PaymentGatewayConfig) -> PaymentGatewayConfig) {
        _uiState.update { state ->
            val next = transform(state.paymentGatewayConfig)
            val clamped = next.copy(qrExpiryMinutes = next.qrExpiryMinutes.coerceIn(3, 15))
            state.copy(
                paymentGatewayConfig = clamped,
                paymentGatewayState = if (clamped.hasCredentials) ConnectionState.OFFLINE else ConnectionState.NOT_SET,
                paymentGatewayStatusNote = if (clamped.hasCredentials) "Ready to save & test" else "Not Connected"
            )
        }
    }

    fun testPaymentGateway() {
        val state = _uiState.value
        _uiState.update {
            it.copy(paymentGatewayState = ConnectionState.CHECKING, paymentGatewayStatusNote = "Testing gateway…")
        }
        viewModelScope.launch {
            val res = AdminApi.testPaymentGateway(state.paymentGatewayConfig, state.supabaseConfig.adminWorkerEndpoint)
            _uiState.update {
                it.copy(
                    paymentGatewayState = res.state,
                    paymentGatewayStatusNote = res.message,
                    toastMessage = res.message
                )
            }
        }
    }

    // --- Settings: Users, Spending & Private Discounts ---
    fun updateUserSearch(query: String) {
        _uiState.update { it.copy(userSearchQuery = query) }
    }

    fun selectUserForSheet(user: ConnectedUserRecord?) {
        _uiState.update { it.copy(selectedUserForSheet = user) }
    }

    fun assignPrivateDiscount(
        userId: String,
        type: DiscountType,
        valueText: String,
        expiresAt: String,
        maxUsesText: String,
        message: String
    ): String? {
        val value = valueText.toDoubleOrNull()
        if (value == null || value <= 0.0) return "Enter a valid positive discount value."
        if (type == DiscountType.PERCENT_OFF && value > 100.0) return "Percent off cannot exceed 100%."
        val maxUses = maxUsesText.toIntOrNull()
        if (maxUses == null || maxUses < 1) return "Max uses must be at least 1."
        if (expiresAt.isBlank()) return "Enter a valid expiry date (YYYY-MM-DD)."

        val discount = PrivateDiscount(
            id = "disc_${System.currentTimeMillis() % 100000}",
            userId = userId,
            type = type,
            value = value,
            message = message.trim().ifBlank { "Thank you for creating with ReelCraft!" },
            maxUses = maxUses,
            usedCount = 0,
            expiresAt = expiresAt.trim(),
            isActive = true
        )
        _uiState.update { state ->
            state.copy(
                privateDiscounts = listOf(discount) + state.privateDiscounts,
                toastMessage = "Private discount staged for $userId (syncs via Admin Worker in LIVE mode)."
            )
        }
        return null
    }

    fun revokePrivateDiscount(discountId: String) {
        _uiState.update { state ->
            state.copy(
                privateDiscounts = state.privateDiscounts.map {
                    if (it.id == discountId) it.copy(isActive = false) else it
                },
                toastMessage = "Private discount revoked."
            )
        }
    }
}
