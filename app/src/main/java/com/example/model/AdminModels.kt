package com.example.model

import kotlin.math.roundToInt

enum class AdminTab(val label: String, val shortLabel: String) {
    OVERVIEW("Overview", "Overview"),
    TEMPLATES("Templates", "Templates"),
    USAGE("Usage", "Usage"),
    SETTINGS("Settings", "Settings")
}

enum class SettingsSubPage(val title: String, val subtitle: String) {
    HUB("Settings", "Connections, security & rates"),
    SUPABASE("Supabase", "Database, storage, RLS & SQL"),
    AI_KEYS("AI Keys", "Keys & per-provider rates"),
    PAYMENTS("Payments", "UPI QR, webhooks & ledger"),
    USERS_DISCOUNTS("Users", "Spending & private rewards"),
    REGION_INSIGHTS("Regions", "Country/state/city (no GPS)"),
    APPEARANCE("Appearance", "Light, Dark, or Night mode"),
    APP_LOCK("App Lock", "SHA-256 PIN, Password & Pattern")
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
    val storageUrlStub: String = "",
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
    val storageAssetUrl: String,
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
  "storage_pack_url": "${escapeJson(storageAssetUrl)}",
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

data class SupabaseStorageStatus(
    val usedGb: Double = 0.0,
    val capGb: Double = 1.0
) {
    val remainingMb: Double get() = ((capGb - usedGb).coerceAtLeast(0.0) * 1024.0)
    val usedRatio: Float get() = if (capGb > 0.0) (usedGb / capGb).toFloat().coerceIn(0f, 1f) else 0f
}

// Settings Sub-Screen Connection Configs (NO hardcoded secret keys)
data class SupabaseConfig(
    val supabaseUrl: String = "",
    val anonKey: String = "",
    val adminWorkerEndpoint: String = ""
) {
    val isConfigured: Boolean get() = supabaseUrl.isNotBlank() && anonKey.isNotBlank()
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

/**
 * Single authoritative AI Keys & Rate config (ONE rate input per provider with exact billing unit).
 */
data class AiKeysConfig(
    val geminiRouterKey: String = "",
    val geminiRatePer1MTokensInr: String = "0",
    val groqWhisperKey: String = "",
    val whisperRatePerSecInr: String = "0",
    val sarvamTtsKey: String = "",
    val sarvamTtsRatePer1kCharsInr: String = "0",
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
    aiKeys: AiKeysConfig,
    includeTranslate: Boolean = false,
    bgRemoveImages: Int = 0,
    heroClipSec: Int = 0
): DurationCostBreakdown {
    val durFactor = (durationSec.coerceAtLeast(1)) / 60.0

    // Gemini blended ₹/1M tokens (~5.8k total tokens per 60s reel) + Groq Whisper ₹/sec
    val geminiRatePer1M = aiKeys.geminiRatePer1MTokensInr.toDoubleOrNull() ?: 0.0
    val whisperPerSec = aiKeys.whisperRatePerSecInr.toDoubleOrNull() ?: 0.0
    val llmCost = (geminiRatePer1M * 0.0058 * durFactor) + (whisperPerSec * durationSec)

    // Sarvam TTS ₹/1,000 chars (~900 spoken chars per 60s narration)
    val ttsRatePer1k = aiKeys.sarvamTtsRatePer1kCharsInr.toDoubleOrNull() ?: 0.0
    val ttsCost = ttsRatePer1k * (0.9 * durFactor)

    // Sarvam Translate ₹/1,000 chars (~900 chars per 60s narration)
    val translateRate = aiKeys.translateRatePer1kCharsInr.toDoubleOrNull() ?: 0.0
    val translateCost = if (includeTranslate) translateRate * (0.9 * durFactor) else 0.0

    // BG Remove ₹/image
    val bgRate = aiKeys.bgRemoveRatePerImageInr.toDoubleOrNull() ?: 0.0
    val bgCost = bgRate * bgRemoveImages.coerceAtLeast(0)

    // Shotstack / Renderer ₹/60s render
    val renderRate = aiKeys.renderRatePer60sInr.toDoubleOrNull() ?: 0.0
    val renderCost = renderRate * durFactor

    // Hero AI Clip ₹/sec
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
