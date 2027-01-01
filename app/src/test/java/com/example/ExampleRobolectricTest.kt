package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `admin vault persists and restores across fresh instance with encryption when locked`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager1 = com.example.security.AdminVaultManager(context)
    val salt = "test_salt_99"
    val locked = com.example.model.LockSettingsState(
      isEnabled = true,
      lockType = com.example.model.LockType.PIN,
      saltHex = salt,
      hashHex = com.example.security.AppLockManager.computeSaltedSha256(salt, "1234")
    )
    val payload = com.example.security.AdminVaultPayload(
      supabaseConfig = com.example.model.SupabaseConfig(
        supabaseUrl = "https://demo.supabase.co",
        anonKey = "anon_placeholder",
        adminWorkerEndpoint = "https://edge.example.com"
      ),
      aiKeysConfig = com.example.model.AiKeysConfig(
        geminiRouterKey = "gem_placeholder",
        geminiRatePer1MTokensInr = "45",
        sarvamTtsRatePer1kCharsInr = "2.50",
        bgRemoveProvider = com.example.model.BgRemoveProvider.SNAPEDIT
      ),
      paymentGatewayConfig = com.example.model.PaymentGatewayConfig(
        provider = com.example.model.PaymentProvider.CASHFREE,
        keyId = "cf_id",
        qrExpiryMinutes = 8
      ),
      savedAtLabel = "14:25"
    )

    val saveResult = manager1.saveVault(payload, locked)
    assertTrue(saveResult.encryptedWithAesGcm)
    assertTrue(saveResult.prefsSaved)
    assertTrue(saveResult.fileSaved)

    // Verify fresh manager instance restores every saved field
    val manager2 = com.example.security.AdminVaultManager(context)
    val restored = manager2.loadVault(locked)
    org.junit.Assert.assertNotNull(restored)
    org.junit.Assert.assertEquals("https://demo.supabase.co", restored!!.supabaseConfig.supabaseUrl)
    org.junit.Assert.assertEquals("45", restored.aiKeysConfig.geminiRatePer1MTokensInr)
    org.junit.Assert.assertEquals("2.50", restored.aiKeysConfig.sarvamTtsRatePer1kCharsInr)
    org.junit.Assert.assertEquals(com.example.model.BgRemoveProvider.SNAPEDIT, restored.aiKeysConfig.bgRemoveProvider)
    org.junit.Assert.assertEquals(com.example.model.PaymentProvider.CASHFREE, restored.paymentGatewayConfig.provider)
    org.junit.Assert.assertEquals(8, restored.paymentGatewayConfig.qrExpiryMinutes)
    org.junit.Assert.assertEquals("14:25", restored.savedAtLabel)
  }
}
