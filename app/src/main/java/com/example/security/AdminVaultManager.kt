package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.model.AiKeysConfig
import com.example.model.BgRemoveProvider
import com.example.model.LockSettingsState
import com.example.model.PaymentGatewayConfig
import com.example.model.PaymentProvider
import com.example.model.SupabaseConfig
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class AdminVaultPayload(
    val supabaseConfig: SupabaseConfig = SupabaseConfig(),
    val aiKeysConfig: AiKeysConfig = AiKeysConfig(),
    val paymentGatewayConfig: PaymentGatewayConfig = PaymentGatewayConfig(),
    val savedAtLabel: String = ""
)

data class VaultSaveResult(
    val savedAtLabel: String,
    val encryptedWithAesGcm: Boolean,
    val prefsSaved: Boolean,
    val fileSaved: Boolean
)

/**
 * Pure JVM + Android API 24+ compatible AES-GCM crypto helper (uses hex encoding, zero java.util.Base64).
 */
object AdminVaultCrypto {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val PREFIX_ENC = "AESGCM1:"
    private const val PREFIX_PLAIN = "PLAIN1:"

    fun deriveKeyFromLockState(lock: LockSettingsState): SecretKey {
        val seed = "${lock.saltHex}::${lock.hashHex}::reelcraft_admin_vault_v1"
        val keyBytes = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encryptAesGcm(plaintext: String, secretKey: SecretKey): String {
        val iv = ByteArray(IV_BYTES)
        SecureRandom().nextBytes(iv)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return PREFIX_ENC + iv.toHex() + ":" + cipherBytes.toHex()
    }

    fun decryptAesGcm(envelope: String, secretKey: SecretKey): String? {
        if (!envelope.startsWith(PREFIX_ENC)) return null
        val parts = envelope.removePrefix(PREFIX_ENC).split(":")
        if (parts.size != 2) return null
        val iv = parts[0].hexToBytesOrNull() ?: return null
        val cipherBytes = parts[1].hexToBytesOrNull() ?: return null
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    fun wrapPlain(plaintext: String): String = PREFIX_PLAIN + plaintext

    fun unwrapPlain(envelope: String): String? =
        if (envelope.startsWith(PREFIX_PLAIN)) envelope.removePrefix(PREFIX_PLAIN) else null

    fun isEncryptedEnvelope(envelope: String): Boolean = envelope.startsWith(PREFIX_ENC)

    private fun ByteArray.toHex(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte) }

    private fun String.hexToBytesOrNull(): ByteArray? {
        if (isEmpty() || length % 2 != 0) return null
        return runCatching {
            ByteArray(length / 2) { index ->
                substring(index * 2, index * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}

/**
 * Dual-store persistent Vault for ReelCraft Admin:
 *  - Store 1: SharedPreferences (fast synchronous mirror, Android equivalent of localStorage)
 *  - Store 2: Internal app file JSON (durable mirror, Android equivalent of IndexedDB)
 *
 * When App Lock is enabled, the entire JSON payload is encrypted at rest using AES-GCM
 * (Keystore-backed master key when available, or lock-derived SHA-256 AES-256 key fallback).
 */
class AdminVaultManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val backupFile = File(appContext.filesDir, FILE_NAME)

    fun saveVault(payload: AdminVaultPayload, lock: LockSettingsState): VaultSaveResult {
        val rawJson = serialize(payload)
        val shouldEncrypt = lock.isEnabled && lock.hasCredential
        val envelope = if (shouldEncrypt) {
            val key = getOrCreateKeystoreKey() ?: AdminVaultCrypto.deriveKeyFromLockState(lock)
            AdminVaultCrypto.encryptAesGcm(rawJson, key)
        } else {
            AdminVaultCrypto.wrapPlain(rawJson)
        }

        val keySource = if (shouldEncrypt) {
            if (hasKeystoreKey()) KEY_SRC_KEYSTORE else KEY_SRC_LOCK_DERIVED
        } else KEY_SRC_NONE

        val prefsOk = prefs.edit()
            .putString(KEY_ENVELOPE, envelope)
            .putString(KEY_SAVED_AT, payload.savedAtLabel)
            .putString(KEY_SOURCE, keySource)
            .commit()

        val fileOk = runCatching {
            val wrapper = JSONObject().apply {
                put("envelope", envelope)
                put("saved_at", payload.savedAtLabel)
                put("key_source", keySource)
            }
            backupFile.writeText(wrapper.toString(), Charsets.UTF_8)
            true
        }.getOrDefault(false)

        return VaultSaveResult(
            savedAtLabel = payload.savedAtLabel,
            encryptedWithAesGcm = shouldEncrypt,
            prefsSaved = prefsOk,
            fileSaved = fileOk
        )
    }

    fun loadVault(lock: LockSettingsState): AdminVaultPayload? {
        val fromPrefs = readFromPrefs()
        val fromFile = readFromFile()
        val record = fromPrefs ?: fromFile ?: return null

        val rawJson = if (AdminVaultCrypto.isEncryptedEnvelope(record.envelope)) {
            val keyCandidates = buildList {
                if (record.keySource == KEY_SRC_KEYSTORE) {
                    getExistingKeystoreKey()?.let { add(it) }
                }
                if (lock.hasCredential) {
                    add(AdminVaultCrypto.deriveKeyFromLockState(lock))
                }
                if (record.keySource != KEY_SRC_KEYSTORE) {
                    getExistingKeystoreKey()?.let { add(it) }
                }
            }
            keyCandidates.firstNotNullOfOrNull { key ->
                AdminVaultCrypto.decryptAesGcm(record.envelope, key)
            }
        } else {
            AdminVaultCrypto.unwrapPlain(record.envelope)
        } ?: return null

        val parsed = deserialize(rawJson, record.savedAtLabel)
        // Heal missing mirror automatically
        if (parsed != null && (fromPrefs == null || fromFile == null)) {
            saveVault(parsed, lock)
        }
        return parsed
    }

    private data class StoredRecord(
        val envelope: String,
        val savedAtLabel: String,
        val keySource: String
    )

    private fun readFromPrefs(): StoredRecord? {
        val env = prefs.getString(KEY_ENVELOPE, null) ?: return null
        if (env.isBlank()) return null
        return StoredRecord(
            envelope = env,
            savedAtLabel = prefs.getString(KEY_SAVED_AT, "") ?: "",
            keySource = prefs.getString(KEY_SOURCE, KEY_SRC_NONE) ?: KEY_SRC_NONE
        )
    }

    private fun readFromFile(): StoredRecord? {
        if (!backupFile.exists()) return null
        return runCatching {
            val obj = JSONObject(backupFile.readText(Charsets.UTF_8))
            val env = obj.optString("envelope", "")
            if (env.isBlank()) null
            else StoredRecord(
                envelope = env,
                savedAtLabel = obj.optString("saved_at", ""),
                keySource = obj.optString("key_source", KEY_SRC_NONE)
            )
        }.getOrNull()
    }

    private fun hasKeystoreKey(): Boolean = getExistingKeystoreKey() != null

    private fun getExistingKeystoreKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    }.getOrNull()

    private fun getOrCreateKeystoreKey(): SecretKey? = getExistingKeystoreKey() ?: runCatching {
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        keyGen.generateKey()
    }.getOrNull()

    private fun serialize(p: AdminVaultPayload): String {
        val supabaseObj = JSONObject().apply {
            put("url", p.supabaseConfig.supabaseUrl)
            put("anon_key", p.supabaseConfig.anonKey)
            put("worker_endpoint", p.supabaseConfig.adminWorkerEndpoint)
        }
        val aiObj = JSONObject().apply {
            put("gemini_key", p.aiKeysConfig.geminiRouterKey)
            put("gemini_rate_1m", p.aiKeysConfig.geminiRatePer1MTokensInr)
            put("groq_key", p.aiKeysConfig.groqWhisperKey)
            put("groq_rate_sec", p.aiKeysConfig.whisperRatePerSecInr)
            put("sarvam_tts_key", p.aiKeysConfig.sarvamTtsKey)
            put("sarvam_tts_rate_1k", p.aiKeysConfig.sarvamTtsRatePer1kCharsInr)
            put("sarvam_translate_key", p.aiKeysConfig.sarvamTranslateKey)
            put("translate_rate_1k", p.aiKeysConfig.translateRatePer1kCharsInr)
            put("bg_provider", p.aiKeysConfig.bgRemoveProvider.name)
            put("bg_key", p.aiKeysConfig.bgRemoveKey)
            put("bg_rate_img", p.aiKeysConfig.bgRemoveRatePerImageInr)
            put("renderer_endpoint", p.aiKeysConfig.rendererEndpoint)
            put("render_rate_60s", p.aiKeysConfig.renderRatePer60sInr)
            put("hero_provider_label", p.aiKeysConfig.heroVideoProviderLabel)
            put("hero_key", p.aiKeysConfig.optionalI2vKey)
            put("hero_rate_sec", p.aiKeysConfig.heroVideoRatePerSecInr)
        }
        val payObj = JSONObject().apply {
            put("provider", p.paymentGatewayConfig.provider.name)
            put("key_id", p.paymentGatewayConfig.keyId)
            put("key_secret", p.paymentGatewayConfig.keySecret)
            put("webhook_secret", p.paymentGatewayConfig.webhookSecret)
            put("qr_expiry_min", p.paymentGatewayConfig.qrExpiryMinutes)
            put("auto_expire", p.paymentGatewayConfig.autoExpireUnpaid)
            put("custom_webhook_url", p.paymentGatewayConfig.customWebhookUrl)
        }
        return JSONObject().apply {
            put("version", 1)
            put("saved_at", p.savedAtLabel)
            put("supabase", supabaseObj)
            put("ai_keys", aiObj)
            put("payments", payObj)
        }.toString()
    }

    private fun deserialize(rawJson: String, fallbackSavedAt: String): AdminVaultPayload? = runCatching {
        val root = JSONObject(rawJson)
        val sup = root.optJSONObject("supabase") ?: JSONObject()
        val ai = root.optJSONObject("ai_keys") ?: JSONObject()
        val pay = root.optJSONObject("payments") ?: JSONObject()

        val bgProvider = runCatching {
            BgRemoveProvider.valueOf(ai.optString("bg_provider", BgRemoveProvider.API4AI.name))
        }.getOrDefault(BgRemoveProvider.API4AI)

        val payProvider = runCatching {
            PaymentProvider.valueOf(pay.optString("provider", PaymentProvider.RAZORPAY.name))
        }.getOrDefault(PaymentProvider.RAZORPAY)

        AdminVaultPayload(
            supabaseConfig = SupabaseConfig(
                supabaseUrl = sup.optString("url", ""),
                anonKey = sup.optString("anon_key", ""),
                adminWorkerEndpoint = sup.optString("worker_endpoint", "")
            ),
            aiKeysConfig = AiKeysConfig(
                geminiRouterKey = ai.optString("gemini_key", ""),
                geminiRatePer1MTokensInr = ai.optString("gemini_rate_1m", "0"),
                groqWhisperKey = ai.optString("groq_key", ""),
                whisperRatePerSecInr = ai.optString("groq_rate_sec", "0"),
                sarvamTtsKey = ai.optString("sarvam_tts_key", ""),
                sarvamTtsRatePer1kCharsInr = ai.optString("sarvam_tts_rate_1k", "0"),
                sarvamTranslateKey = ai.optString("sarvam_translate_key", ""),
                translateRatePer1kCharsInr = ai.optString("translate_rate_1k", "2.00"),
                bgRemoveProvider = bgProvider,
                bgRemoveKey = ai.optString("bg_key", ""),
                bgRemoveRatePerImageInr = ai.optString("bg_rate_img", "0.47"),
                rendererEndpoint = ai.optString("renderer_endpoint", ""),
                renderRatePer60sInr = ai.optString("render_rate_60s", "2.20"),
                heroVideoProviderLabel = ai.optString("hero_provider_label", "Wan / Kling / Veo"),
                optionalI2vKey = ai.optString("hero_key", ""),
                heroVideoRatePerSecInr = ai.optString("hero_rate_sec", "0")
            ),
            paymentGatewayConfig = PaymentGatewayConfig(
                provider = payProvider,
                keyId = pay.optString("key_id", ""),
                keySecret = pay.optString("key_secret", ""),
                webhookSecret = pay.optString("webhook_secret", ""),
                qrExpiryMinutes = pay.optInt("qr_expiry_min", 5).coerceIn(3, 15),
                autoExpireUnpaid = pay.optBoolean("auto_expire", true),
                customWebhookUrl = pay.optString("custom_webhook_url", "")
            ),
            savedAtLabel = root.optString("saved_at", fallbackSavedAt).ifBlank { fallbackSavedAt }
        )
    }.getOrNull()

    companion object {
        const val PREFS_NAME = "reelcraft_admin_vault_prefs"
        const val FILE_NAME = "reelcraft_admin_vault.json"
        private const val KEY_ENVELOPE = "vault_envelope"
        private const val KEY_SAVED_AT = "vault_saved_at"
        private const val KEY_SOURCE = "vault_key_source"
        private const val KEY_SRC_NONE = "none"
        private const val KEY_SRC_KEYSTORE = "keystore"
        private const val KEY_SRC_LOCK_DERIVED = "lock_derived"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "reelcraft_admin_vault_master_key"
    }
}
