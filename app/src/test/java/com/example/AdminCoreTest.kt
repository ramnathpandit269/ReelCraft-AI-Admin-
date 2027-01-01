package com.example

import com.example.config.SchemaContract
import com.example.model.ReelTemplate
import com.example.model.SlotType
import com.example.model.TemplateCategory
import com.example.model.TemplateSeoMetadata
import com.example.model.TemplateSlot
import com.example.model.TemplateWorkflowStatus
import com.example.security.AppLockManager
import com.example.services.AdminApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminCoreTest {

    @Test
    fun schemaContract_containsAllTenLockedTables() {
        val names = SchemaContract.TABLES.map { it.name }.toSet()
        val expected = setOf(
            "templates",
            "user_profiles",
            "wallets",
            "reels",
            "ai_usage_logs",
            "payments",
            "user_discounts",
            "region_stats",
            "app_config",
            "admin_audit_logs"
        )
        assertEquals(expected, names)
        assertEquals(6, SchemaContract.SQL_TEMPLATES.size)
        assertTrue(AdminApi.initialTableAudit().all { it.rowCount == null && it.rlsEnabled == null })
        assertTrue(SchemaContract.SQL_TEMPLATES.any { it.id == "payments_rls" && it.sql.contains("order_id TEXT NOT NULL UNIQUE") })
        assertTrue(SchemaContract.SQL_TEMPLATES.any { it.id == "user_discounts_rls" && it.sql.contains("auth.uid() = user_id") })
        assertTrue(SchemaContract.SQL_TEMPLATES.any { it.id == "region_stats_rls" && it.sql.contains("reelcraft_admin") })
    }

    @Test
    fun paymentGatewayAndPrivateDiscount_helpersWorkCorrectly() {
        val gw = com.example.model.PaymentGatewayConfig(
            provider = com.example.model.PaymentProvider.RAZORPAY,
            qrExpiryMinutes = 5
        )
        assertFalse(gw.hasCredentials)
        assertTrue(gw.resolvedWebhookUrl("https://worker.example.com/").endsWith("/webhooks/payments/razorpay"))

        val disc = com.example.model.PrivateDiscount(
            id = "d1",
            userId = "u1",
            type = com.example.model.DiscountType.PERCENT_OFF,
            value = 25.0,
            message = "Thanks!",
            maxUses = 3,
            usedCount = 1,
            expiresAt = "2027-01-31"
        )
        assertEquals(2, disc.remainingUses)
        assertEquals("25% OFF", disc.valueLabel)
    }

    @Test
    fun themeMode_cyclesLightDarkNightAndDefinesExactPalettes() {
        val light = com.example.ui.theme.ThemeMode.LIGHT
        assertEquals(com.example.ui.theme.ThemeMode.DARK, light.next())
        assertEquals(com.example.ui.theme.ThemeMode.NIGHT, com.example.ui.theme.ThemeMode.DARK.next())
        assertEquals(light, com.example.ui.theme.ThemeMode.NIGHT.next())
        assertFalse(light.isDark)
        assertTrue(com.example.ui.theme.ThemeMode.DARK.isDark)
        assertTrue(com.example.ui.theme.ThemeMode.NIGHT.isDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF7F7F5), com.example.ui.theme.LightStudioPalette.bg)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF0F1012), com.example.ui.theme.DarkStudioPalette.bg)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF090807), com.example.ui.theme.NightStudioPalette.bg)
    }

    @Test
    fun saltedSha256_isDeterministicWithSameSaltAndUniqueAcrossSalts() {
        val h1 = AppLockManager.computeSaltedSha256("salt_one", "4829")
        val h2 = AppLockManager.computeSaltedSha256("salt_one", "4829")
        val h3 = AppLockManager.computeSaltedSha256("salt_two", "4829")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertEquals(64, h1.length)
    }

    @Test
    fun sqlSafetyInspector_blocksDestructiveAndUnguardedQueries() {
        assertNotNull(AdminApi.inspectSqlSafety("DROP TABLE public.templates;"))
        assertNotNull(AdminApi.inspectSqlSafety("TRUNCATE public.reels;"))
        assertNotNull(AdminApi.inspectSqlSafety("DELETE FROM public.wallets;"))
        assertNotNull(AdminApi.inspectSqlSafety("UPDATE public.wallets SET balance_inr = 0;"))

        assertNull(AdminApi.inspectSqlSafety("DELETE FROM public.reels WHERE id = '123';"))
        assertNull(AdminApi.inspectSqlSafety("SELECT * FROM public.templates LIMIT 10;"))
    }

    @Test
    fun templatePricing_versionBump_andBlueprintJsonWorkCorrectly() {
        val tpl = ReelTemplate(
            id = "tpl_test",
            title = "Launch Reel",
            category = TemplateCategory.CREATOR,
            priceInr = 29,
            mrpInr = 58,
            estimatedApiCostInr = 5.0,
            durationSec = 15,
            fps = 30,
            aspectRatios = listOf("9:16"),
            slots = 1,
            bpm = 120,
            audioSearchKeyword = "upbeat",
            igReelUrl = "",
            videoLanguages = listOf("Hindi"),
            storageAssetUrl = "",
            isActive = false,
            workflowStatus = TemplateWorkflowStatus.DRAFT,
            versionTag = "v1.0",
            timelineSlots = listOf(TemplateSlot("s1", 0.0, 5.0, SlotType.VIDEO, "Intro clip")),
            seo = TemplateSeoMetadata(
                seoTitle = "Launch Reel",
                metaDescription = "Quick creator launch pack",
                searchKeywordsCsv = "launch, reel",
                instagramHashtags = "#reelcraft"
            )
        )

        assertEquals(50, tpl.discountPercent)
        assertEquals(39.35, tpl.playStorePriceInr, 0.01)
        assertEquals("v1.1", tpl.bumpMinorVersion())
        assertTrue(tpl.seo.hasCompleteSeo)
        assertFalse(tpl.canRollback)

        val json = tpl.toBlueprintJson()
        assertTrue(json.contains("\"id\": \"tpl_test\""))
        assertTrue(json.contains("\"timeline_slots\""))
        assertTrue(json.contains("\"seo\""))
        assertTrue(json.contains("\"storage_pack_url\": \"\""))
        assertTrue(json.contains("\"include_whatsapp_price_badge\": false"))

        val withBadgeJson = tpl.copy(includeWhatsappPriceBadge = true).toBlueprintJson()
        assertTrue(withBadgeJson.contains("\"include_whatsapp_price_badge\": true"))
    }

    @Test
    fun bgRemoveProviders_excludeClosedRemoveBg() {
        val names = com.example.model.BgRemoveProvider.entries.map { it.displayName }
        assertEquals(listOf("API4AI", "Stability AI", "SnapEdit"), names)
        assertFalse(names.any { it.contains("remove.bg", ignoreCase = true) })
    }

    @Test
    fun durationCostBreakdown_scalesWithSingleProviderRatesAndStoreTaxes() {
        val keys = com.example.model.AiKeysConfig(
            geminiRatePer1MTokensInr = "100",
            whisperRatePerSecInr = "0.05",
            sarvamTtsRatePer1kCharsInr = "3.00",
            translateRatePer1kCharsInr = "2.00",
            bgRemoveRatePerImageInr = "0.47",
            renderRatePer60sInr = "2.20",
            heroVideoRatePerSecInr = "3.00"
        )

        val c30 = com.example.model.computeDurationCostBreakdown(30, keys, includeTranslate = true, bgRemoveImages = 2, heroClipSec = 4)
        val c60 = com.example.model.computeDurationCostBreakdown(60, keys, includeTranslate = true, bgRemoveImages = 2, heroClipSec = 4)
        val c90 = com.example.model.computeDurationCostBreakdown(90, keys, includeTranslate = true, bgRemoveImages = 2, heroClipSec = 4)

        assertTrue(c90.actualCostInr > c60.actualCostInr)
        assertTrue(c60.actualCostInr > c30.actualCostInr)
        assertEquals(c60.actualCostInr * 2.0, c60.safetyBufferInr, 0.001)
        assertEquals(c60.safetyBufferInr * 1.18, c60.recommendedWebUpiPriceInr, 0.001)
        assertEquals(c60.safetyBufferInr * 1.15 * 1.18, c60.recommendedPlayStorePriceInr, 0.001)
        // Sarvam TTS scales per 1,000 chars (~900 chars per 60s = 0.9 * rate)
        assertEquals(2.70, c60.ttsCostInr, 0.001)
        assertEquals(0.94, c60.bgRemoveCostInr, 0.001)
        assertEquals(12.0, c60.heroClipCostInr, 0.001)
        assertEquals(2.20, c60.renderCostInr, 0.001)
        assertEquals(1.80, c60.translateCostInr, 0.001)
    }

    @Test
    fun adminVaultCrypto_encryptsAndDecryptsWithAesGcm() {
        val lock = com.example.model.LockSettingsState(
            isEnabled = true,
            lockType = com.example.model.LockType.PIN,
            saltHex = "abc123salt",
            hashHex = AppLockManager.computeSaltedSha256("abc123salt", "4829")
        )
        val wrongLock = lock.copy(saltHex = "other_salt")
        val key = com.example.security.AdminVaultCrypto.deriveKeyFromLockState(lock)
        val wrongKey = com.example.security.AdminVaultCrypto.deriveKeyFromLockState(wrongLock)

        val secret = "{\"gemini\":\"test_secret_value_123\"}"
        val envelope = com.example.security.AdminVaultCrypto.encryptAesGcm(secret, key)

        assertTrue(com.example.security.AdminVaultCrypto.isEncryptedEnvelope(envelope))
        assertFalse(envelope.contains("test_secret_value_123"))
        assertEquals(secret, com.example.security.AdminVaultCrypto.decryptAesGcm(envelope, key))
        assertNull(com.example.security.AdminVaultCrypto.decryptAesGcm(envelope, wrongKey))
    }
}
