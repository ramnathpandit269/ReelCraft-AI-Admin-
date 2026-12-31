package com.example.model

import kotlin.math.roundToInt

enum class AdminTab(val label: String, val shortLabel: String) {
    OVERVIEW("Overview", "Overview"),
    TEMPLATES("Templates", "Templates"),
    USAGE("Usage", "Usage"),
    SETTINGS("Settings", "Settings")
}

enum class SettingsSubPage(val title: String, val subtitle: String) {
    HUB("Settings", "Connections, security & pricing rates"),
    SUPABASE("Supabase Panel", "Database schema, RLS audit & SQL editor"),
    R2_WORKER("Cloudflare R2 & Worker", "Storage quotas, cron cleanup & upload test"),
    AI_KEYS("AI Keys & Token Costs", "Secret keys note & editable per-model rates"),
    PAYMENTS("Payments & Gateway", "Dynamic UPI QR, webhooks & ledger"),
    USERS_DISCOUNTS("Users & Private Discounts", "Spending summary & account-only rewards"),
    REGION_INSIGHTS("Region Insights", "Coarse country/state/city counts (no GPS)"),
    APPEARANCE("Appearance", "Choose Light, Dark, or Night eye-care mode"),
    APP_LOCK("App Lock & Security", "3-mode salted SHA-256 access lock")
}

enum class ConnectionState(val label: String) {
    NOT_SET("NOT SET"),
    CHECKING("CHECKING"),
    CONNECTED("CONNECTED"),
    OFFLINE("OFFLINE")
}

enum class LockType(val displayName: String, val shortName: String, val hint: String) {
    PIN("Number PIN", "PIN", "4–6 digit numeric code"),
    PASSWORD("Text Password", "Password", "Min 4 letters or numbers"),
    PATTERN("3×3 Pattern", "Pattern", "Connect at least 4 dots")
}

data class LockSettingsState(
    val isEnabled: Boolean = false,
    val lockType: LockType = LockType.PIN,
    val saltHex: String = "",
    val hashHex: String = "",
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L
) {
    val hasCredential: Boolean get() = saltHex.isNotBlank() && hashHex.isNotBlank()
    val hashFingerprint: String
        get() = if (hashHex.length >= 16) "${hashHex.take(8)}…${hashHex.takeLast(8)}" else "Not set"
}

enum class TemplateCategory(val slug: String, val displayName: String) {
    BUSINESS("business", "Business"),
    CREATOR("creator", "Creator"),
    REELS_VFX("reels-vfx", "Reels VFX"),
    NATURE("nature", "Nature"),
    GADGET("gadget", "Gadget"),
    MUSIC("music", "Music"),
    COACHING("coaching", "Coaching")
}

enum class TemplateWorkflowStatus(val label: String) {
    DRAFT("Draft"),
    TESTING("Testing"),
    LIVE("Live"),
    HIDDEN("Hidden")
}

enum class SlotType(val label: String, val slug: String) {
    PHOTO("Photo", "photo"),
    VIDEO("Video", "video"),
    TEXT("Text", "text"),
    LOGO("Logo", "logo")
}

data class TemplateSlot(
    val id: String,
    val startSec: Double,
    val endSec: Double,
    val type: SlotType,
    val hintLabel: String
)

data class TemplateAssetState(
    val kind: String,
    val fileName: String = "",
    val sizeMb: Double = 0.0,
    val progress: Float = 0f,
    val isUploading: Boolean = false,
    val isUploaded: Boolean = false,
    val r2UrlStub: String = "",
    val errorMessage: String? = null
)

data class TemplateSeoMetadata(
    val seoTitle: String = "",
    val metaDescription: String = "",
    val searchKeywordsCsv: String = "",
    val instagramHashtags: String = "",
    val demoReelUrl: String = ""
) {
    val keywordList: List<String>
        get() = searchKeywordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val hasCompleteSeo: Boolean
        get() = seoTitle.isNotBlank() &&
            metaDescription.isNotBlank() &&
            keywordList.isNotEmpty() &&
            instagramHashtags.isNotBlank()

    fun fullCaptionText(): String = buildString {
        if (seoTitle.isNotBlank()) appendLine(seoTitle.trim())
        if (metaDescription.isNotBlank()) {
            if (isNotEmpty()) appendLine()
            appendLine(metaDescription.trim())
        }
        if (instagramHashtags.isNotBlank()) {
            if (isNotEmpty()) appendLine()
            append(instagramHashtags.trim())
        }
    }.trim()
}

data class TemplateVersionSnapshot(
    val versionTag: String,
    val savedAtLabel: String,
    val status: TemplateWorkflowStatus,
    val priceInr: Int,
    val mrpInr: Int,
    val slotsCount: Int,
    val summary: String,
    val titleSnapshot: String,
    val durationSecSnapshot: Int,
    val bpmSnapshot: Int,
    val slotsSnapshot: List<TemplateSlot>,
    val seoSnapshot: TemplateSeoMetadata
)

data class ReelTemplate(
    val id: String,
    val title: String,
    val category: TemplateCategory,
    val priceInr: Int,
    val mrpInr: Int = priceInr,
    val estimatedApiCostInr: Double = 0.0,
    val durationSec: Int,
    val fps: Int = 30,
    val aspectRatios: List<String> = listOf("9:16"),
    val slots: Int,
    val bpm: Int,
    val audioSearchKeyword: String,
    val igReelUrl: String,
    val videoLanguages: List<String>,
    val r2UploadUrl: String,
    val isActive: Boolean,
    val workflowStatus: TemplateWorkflowStatus = TemplateWorkflowStatus.DRAFT,
    val versionTag: String = "v1.0",
    val versionHistory: List<TemplateVersionSnapshot> = emptyList(),
    val timelineSlots: List<TemplateSlot> = emptyList(),
    val seo: TemplateSeoMetadata = TemplateSeoMetadata(),
    val previewVideoAsset: TemplateAssetState = TemplateAssetState(kind = "preview_mp4"),
    val posterAsset: TemplateAssetState = TemplateAssetState(kind = "poster_img"),
    val audioPackAsset: TemplateAssetState = TemplateAssetState(kind = "audio_pack"),
    val includeWhatsappPriceBadge: Boolean = false
) {
    val formattedPrice: String get() = if (priceInr <= 0) "FREE" else "₹$priceInr"

    val discountPercent: Int
        get() = if (mrpInr > priceInr && mrpInr > 0) {
            (((mrpInr - priceInr).toDouble() / mrpInr.toDouble()) * 100.0).roundToInt().coerceIn(0, 99)
        } else 0

    val playStorePriceInr: Double
        get() {
            if (priceInr <= 0) return 0.0
            val withFee = priceInr * 1.15
            return (withFee * 1.18 * 100).roundToInt() / 100.0
        }

    val netProfitInr: Double
        get() {
            val baseRevenue = if (priceInr <= 0) 0.0 else priceInr / 1.18
            return ((baseRevenue - estimatedApiCostInr) * 100).roundToInt() / 100.0
        }

    val requiredPhotosCount: Int
        get() = timelineSlots.count { it.type == SlotType.PHOTO }

    val requiredClipsCount: Int
        get() = timelineSlots.count { it.type == SlotType.VIDEO }

    val requiredInputsSummary: String
        get() {
            val photos = requiredPhotosCount
            val clips = requiredClipsCount
            val texts = timelineSlots.count { it.type == SlotType.TEXT }
            val logos = timelineSlots.count { it.type == SlotType.LOGO }
            return buildList {
                if (photos > 0) add("$photos Photo${if (photos == 1) "" else "s"}")
                if (clips > 0) add("$clips Clip${if (clips == 1) "" else "s"}")
                if (texts > 0) add("$texts Text")
                if (logos > 0) add("$logos Logo")
            }.ifEmpty { listOf("No slots") }.joinToString(" · ")
        }

    val canRollback: Boolean get() = versionHistory.isNotEmpty()

    fun bumpMinorVersion(): String {
        val clean = versionTag.removePrefix("v").split(".")
        val major = clean.getOrNull(0)?.toIntOrNull() ?: 1
        val minor = clean.getOrNull(1)?.toIntOrNull() ?: 0
        return "v$major.${minor + 1}"
    }

    fun toSnapshot(savedAtLabel: String, summary: String): TemplateVersionSnapshot =
        TemplateVersionSnapshot(
            versionTag = versionTag,
            savedAtLabel = savedAtLabel,
            status = workflowStatus,
            priceInr = priceInr,
            mrpInr = mrpInr,
            slotsCount = timelineSlots.size,
            summary = summary,
            titleSnapshot = title,
            durationSecSnapshot = durationSec,
            bpmSnapshot = bpm,
            slotsSnapshot = timelineSlots,
            seoSnapshot = seo
        )

    fun toBlueprintJson(): String {
        val langs = videoLanguages.joinToString(", ") { "\"${escapeJson(it)}\"" }
        val ratios = aspectRatios.joinToString(", ") { "\"${escapeJson(it)}\"" }
        val keywords = seo.keywordList.joinToString(", ") { "\"${escapeJson(it)}\"" }
        val slotsJson = if (timelineSlots.isEmpty()) "[]" else {
            timelineSlots.mapIndexed { idx, slot ->
                """    { "slot": ${idx + 1}, "start_sec": ${slot.startSec}, "end_sec": ${slot.endSec}, "type": "${slot.type.slug}", "hint": "${escapeJson(slot.hintLabel)}" }"""
            }.joinToString(",\n", prefix = "[\n", postfix = "\n  ]")
        }
        return """
{
  "id": "${escapeJson(id)}",
  "version": "$versionTag",
  "status": "${workflowStatus.name.lowercase()}",
  "title": "${escapeJson(title)}",
  "category": "${category.slug}",
  "mrp_inr": $mrpInr,
  "selling_price_inr": $priceInr,
  "discount_percent": $discountPercent,
  "play_store_price_inr": $playStorePriceInr,
  "est_api_cost_inr": $estimatedApiCostInr,
  "net_profit_inr": $netProfitInr,
  "duration_sec": $durationSec,
  "fps": $fps,
  "aspect_ratios": [$ratios],
  "bpm": $bpm,
  "timeline_slots": $slotsJson,
  "seo": {
    "title": "${escapeJson(seo.seoTitle)}",
    "description": "${escapeJson(seo.metaDescription)}",
    "keywords": [$keywords],
    "hashtags": "${escapeJson(seo.instagramHashtags)}",
    "demo_reel_url": "${escapeJson(seo.demoReelUrl)}"
  },
  "audio_search_keyword": "${escapeJson(audioSearchKeyword)}",
  "ig_reel_url": "${escapeJson(igReelUrl)}",
  "video_languages": [$langs],
  "r2_pack_url": "${escapeJson(r2UploadUrl)}",
  "include_whatsapp_price_badge": $includeWhatsappPriceBadge,
  "is_active": $isActive
}
        """.trimIndent()
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}

// Per-User & Per-Video Token Usage Ledger row (maps 1:1 to SchemaContract.TABLE_AI_USAGE_LOGS)
data class TokenUsageEntry(
    val id: String,
    val userLabel: String,
    val reelOrTemplate: String,
    val model: String,
    val inputTokens: Long,
    val outputTokens: Long,
    val videoSec: Double,
    val actualCostInr: Double,
    val userPaidInr: Double,
    val netProfitInr: Double,
    val createdAt: String
)

// Editable per-model rate configuration feeding the Pricing & Token Calculator
data class ModelRateConfig(
    val id: String,
    val displayName: String,
    val modeLabel: String,
    val inputRatePer1MInr: String = "0",
    val outputRatePer1MInr: String = "0",
    val perSecondRateInr: String = "0"
)

data class MaintenanceConfig(
    val enabled: Boolean = false,
    val message: String = ""
)

data class AppRolloutConfig(
    val latestAndroidVersion: String = "1.0.0",
    val minRequiredVersion: String = "1.0.0",
    val forceUpdate: Boolean = false,
    val updateMessage: String = "",
    val rolloutPercent: Int = 100
)

data class StorageUsage(
    val tempUploadsGb: Double = 0.0,
    val tempUploadsCapGb: Double = 5.0,
    val templatePacksGb: Double = 0.0,
    val templatePacksCapGb: Double = 5.0
)

data class CronCleanupStatus(
    val lastCleanupLabel: String? = null,
    val filesRemoved: Int? = null,
    val freedMb: Int? = null,
    val scheduleLabel: String = "Every 2 hours"
)

// Settings Sub-Screen Connection Configs (NO hardcoded secret keys)
data class SupabaseConfig(
    val supabaseUrl: String = "",
    val anonKey: String = "",
    val adminWorkerEndpoint: String = ""
) {
    val isConfigured: Boolean get() = supabaseUrl.isNotBlank() && anonKey.isNotBlank()
}

data class R2WorkerConfig(
    val workerGatewayUrl: String = "",
    val bucketName: String = "",
    val templateQuotaGb: Double = 5.0,
    val tempQuotaGb: Double = 5.0
) {
    val isConfigured: Boolean get() = workerGatewayUrl.isNotBlank() && bucketName.isNotBlank()
}

enum class BgRemoveProvider(val displayName: String, val slug: String) {
    API4AI("API4AI", "api4ai"),
    STABILITY_AI("Stability AI", "stability_ai"),
    SNAPEDIT("SnapEdit", "snapedit")
}

enum class AiSlotStatus(val label: String) {
    NOT_CONNECTED("Not Connected"),
    CHECKING("Testing…"),
    READY("Ready")
}

data class AiKeysConfig(
    val geminiRouterKey: String = "",
    val groqWhisperKey: String = "",
    val sarvamTtsKey: String = "",
    // Batch 6: Missing API slots (zero hardcoded keys; Worker secrets in LIVE mode)
    val sarvamTranslateKey: String = "",
    val translateRatePer1kCharsInr: String = "2.00",
    val bgRemoveProvider: BgRemoveProvider = BgRemoveProvider.API4AI,
    val bgRemoveKey: String = "",
    val bgRemoveRatePerImageInr: String = "0.47",
    val rendererEndpoint: String = "",
    val renderRatePer60sInr: String = "2.20",
    val heroVideoProviderLabel: String = "Wan / Kling / Veo",
    val optionalI2vKey: String = "",
    val heroVideoRatePerSecInr: String = "0"
) {
    val hasAnyKey: Boolean
        get() = geminiRouterKey.isNotBlank() ||
            groqWhisperKey.isNotBlank() ||
            sarvamTtsKey.isNotBlank() ||
            sarvamTranslateKey.isNotBlank() ||
            bgRemoveKey.isNotBlank() ||
            rendererEndpoint.isNotBlank() ||
            optionalI2vKey.isNotBlank()
}

data class DurationCostBreakdown(
    val durationSec: Int,
    val llmCostInr: Double,
    val ttsCostInr: Double,
    val translateCostInr: Double,
    val bgRemoveCostInr: Double,
    val renderCostInr: Double,
    val heroClipCostInr: Double
) {
    val actualCostInr: Double
        get() = llmCostInr + ttsCostInr + translateCostInr + bgRemoveCostInr + renderCostInr + heroClipCostInr
    val safetyBufferInr: Double
        get() = actualCostInr * 2.0
    val recommendedWebUpiPriceInr: Double
        get() = safetyBufferInr * 1.18
    val recommendedPlayStorePriceInr: Double
        get() = safetyBufferInr * 1.15 * 1.18
}

fun computeDurationCostBreakdown(
    durationSec: Int,
    modelRates: List<ModelRateConfig>,
    aiKeys: AiKeysConfig,
    includeTranslate: Boolean = false,
    bgRemoveImages: Int = 0,
    heroClipSec: Int = 0
): DurationCostBreakdown {
    val durFactor = (durationSec.coerceAtLeast(1)) / 60.0
    val gemini = modelRates.firstOrNull { it.id == "gemini_flash" }
    val groq = modelRates.firstOrNull { it.id == "groq_whisper" }
    val sarvamTts = modelRates.firstOrNull { it.id == "sarvam_tts" }

    val inPer1M = gemini?.inputRatePer1MInr?.toDoubleOrNull() ?: 0.0
    val outPer1M = gemini?.outputRatePer1MInr?.toDoubleOrNull() ?: 0.0
    val whisperPerSec = groq?.perSecondRateInr?.toDoubleOrNull() ?: 0.0
    val ttsInPer1M = sarvamTts?.inputRatePer1MInr?.toDoubleOrNull() ?: 0.0
    val ttsOutPer1M = sarvamTts?.outputRatePer1MInr?.toDoubleOrNull() ?: 0.0

    // Baseline token scaling proportional to reel duration (~4k in / 1.8k out per 60s)
    val llmCost = (inPer1M * 0.004 * durFactor) + (outPer1M * 0.0018 * durFactor) + (whisperPerSec * durationSec)
    val ttsCost = (ttsInPer1M * 0.002 * durFactor) + (ttsOutPer1M * 0.002 * durFactor)

    // Optional translation (~900 chars per 60s narration)
    val translateRate = aiKeys.translateRatePer1kCharsInr.toDoubleOrNull() ?: 0.0
    val translateCost = if (includeTranslate) translateRate * (0.9 * durFactor) else 0.0

    // Background removal images
    val bgRate = aiKeys.bgRemoveRatePerImageInr.toDoubleOrNull() ?: 0.0
    val bgCost = bgRate * bgRemoveImages.coerceAtLeast(0)

    // Template video renderer (Remotion Lambda / FFmpeg Worker per 60s)
    val renderRate = aiKeys.renderRatePer60sInr.toDoubleOrNull() ?: 0.0
    val renderCost = renderRate * durFactor

    // Optional 3-5s AI Hero Video clip
    val heroRate = aiKeys.heroVideoRatePerSecInr.toDoubleOrNull() ?: 0.0
    val heroCost = heroRate * heroClipSec.coerceAtLeast(0)

    return DurationCostBreakdown(
        durationSec = durationSec,
        llmCostInr = llmCost,
        ttsCostInr = ttsCost,
        translateCostInr = translateCost,
        bgRemoveCostInr = bgCost,
        renderCostInr = renderCost,
        heroClipCostInr = heroCost
    )
}

data class TableAuditRow(
    val tableName: String,
    val purpose: String,
    val columnsSummary: String,
    val rowCount: Int? = null,
    val rlsEnabled: Boolean? = null
)

data class SqlDangerWarning(
    val headline: String,
    val detail: String
)

data class SqlExecutionResult(
    val columns: List<String>,
    val rows: List<List<String>>,
    val executionMs: Int,
    val summaryNote: String
)

val ALL_VIDEO_LANGUAGES = listOf("Hindi", "English", "Hinglish", "Tamil", "Telugu", "Marathi", "Gujarati", "Punjabi")
val ALL_ASPECT_RATIOS = listOf("9:16", "4:5", "1:1")
val ALL_FPS_OPTIONS = listOf(24, 30, 60)

// --- Batch 4: Payments & Gateway Models ---
enum class PaymentProvider(val displayName: String, val slug: String) {
    RAZORPAY("Razorpay", "razorpay"),
    CASHFREE("Cashfree", "cashfree"),
    PHONEPE("PhonePe PG", "phonepe"),
    PLAY_BILLING("Google Play Billing", "google_play")
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    CAPTURED("Captured"),
    EXPIRED("Expired"),
    FAILED("Failed")
}

data class PaymentGatewayConfig(
    val provider: PaymentProvider = PaymentProvider.RAZORPAY,
    val keyId: String = "",
    val keySecret: String = "",
    val webhookSecret: String = "",
    val qrExpiryMinutes: Int = 5,
    val autoExpireUnpaid: Boolean = true,
    val customWebhookUrl: String = ""
) {
    val hasCredentials: Boolean
        get() = if (provider == PaymentProvider.PLAY_BILLING) {
            keyId.isNotBlank() || webhookSecret.isNotBlank()
        } else {
            keyId.isNotBlank() && keySecret.isNotBlank()
        }

    fun resolvedWebhookUrl(workerBaseUrl: String): String {
        if (customWebhookUrl.isNotBlank()) return customWebhookUrl.trim()
        val base = workerBaseUrl.trimEnd('/')
        return if (base.isNotBlank()) "$base/webhooks/payments/${provider.slug}"
        else "https://<your-worker>/webhooks/payments/${provider.slug}"
    }
}

data class PaymentLedgerEntry(
    val id: String,
    val orderId: String,
    val userLabel: String,
    val packName: String,
    val amountInr: Double,
    val status: PaymentStatus,
    val creditsAdded: Int,
    val createdAt: String
)

// --- Batch 4: Users, Spending & Private Discounts Models ---
enum class DiscountType(val label: String, val slug: String, val unitHint: String) {
    PERCENT_OFF("Percent Off (%)", "percent_off", "e.g. 20"),
    FLAT_INR("Flat ₹ Off", "flat_inr", "e.g. 50"),
    BONUS_CREDITS("Bonus Credits", "bonus_credits", "e.g. 25")
}

data class PrivateDiscount(
    val id: String,
    val userId: String,
    val type: DiscountType,
    val value: Double,
    val message: String,
    val maxUses: Int,
    val usedCount: Int,
    val expiresAt: String,
    val isActive: Boolean = true
) {
    val remainingUses: Int get() = (maxUses - usedCount).coerceAtLeast(0)
    val valueLabel: String
        get() = when (type) {
            DiscountType.PERCENT_OFF -> "${if (value % 1.0 == 0.0) value.toInt() else value}% OFF"
            DiscountType.FLAT_INR -> "₹${if (value % 1.0 == 0.0) value.toInt() else value} OFF"
            DiscountType.BONUS_CREDITS -> "+${value.toInt()} Credits"
        }
}

data class UserVideoSummaryRow(
    val id: String,
    val templateTitle: String,
    val category: String,
    val durationSec: Int,
    val language: String,
    val aspectRatio: String,
    val tokenCostInr: Double,
    val status: String
)

data class ConnectedUserRecord(
    val userId: String,
    val displayName: String,
    val email: String,
    val totalReels: Int,
    val topCategory: String,
    val totalSpentInr: Double,
    val netProfitInr: Double,
    val walletBalanceInr: Double,
    val videoSummaries: List<UserVideoSummaryRow> = emptyList()
)

// --- Batch 4: Coarse Privacy-Safe Region Analytics ---
data class RegionStatRow(
    val id: String,
    val country: String,
    val state: String,
    val city: String,
    val activeUsers: Int,
    val updatedAt: String
)

fun defaultModelRates(): List<ModelRateConfig> = listOf(
    ModelRateConfig("gemini_flash", "Gemini / AI Router", "PER 1M TOKENS"),
    ModelRateConfig("groq_whisper", "Groq Whisper", "PER VIDEO SEC"),
    ModelRateConfig("sarvam_tts", "Sarvam TTS", "PER 1M TOKENS"),
    ModelRateConfig("i2v_render", "I2V Video Model (Opt.)", "PER VIDEO SEC")
)
