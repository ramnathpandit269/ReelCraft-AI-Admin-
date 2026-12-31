package com.example.security

import android.content.Context
import com.example.model.LockSettingsState
import com.example.model.LockType
import java.security.MessageDigest
import java.security.SecureRandom

class AppLockManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    fun loadState(): LockSettingsState {
        val typeName = prefs.getString(KEY_TYPE, LockType.PIN.name) ?: LockType.PIN.name
        val type = runCatching { LockType.valueOf(typeName) }.getOrDefault(LockType.PIN)
        return LockSettingsState(
            isEnabled = prefs.getBoolean(KEY_ENABLED, false),
            lockType = type,
            saltHex = prefs.getString(KEY_SALT, "") ?: "",
            hashHex = prefs.getString(KEY_HASH, "") ?: "",
            failedAttempts = prefs.getInt(KEY_FAILED, 0),
            lockoutUntilMillis = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        )
    }

    fun saveCredential(type: LockType, secret: String): LockSettingsState {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val saltHex = salt.toHex()
        val hashHex = computeSaltedSha256(saltHex, secret.trim())

        prefs.edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_TYPE, type.name)
            .putString(KEY_SALT, saltHex)
            .putString(KEY_HASH, hashHex)
            .putInt(KEY_FAILED, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()

        return loadState()
    }

    fun disableLock(): LockSettingsState {
        prefs.edit()
            .putBoolean(KEY_ENABLED, false)
            .putString(KEY_SALT, "")
            .putString(KEY_HASH, "")
            .putInt(KEY_FAILED, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()

        return loadState()
    }

    fun verifySecret(secret: String, state: LockSettingsState): Boolean {
        if (!state.hasCredential) return false
        val expectedBytes = state.hashHex.hexToBytesOrNull() ?: return false
        val candidateHex = computeSaltedSha256(state.saltHex, secret.trim())
        val candidateBytes = candidateHex.hexToBytesOrNull() ?: return false
        return MessageDigest.isEqual(expectedBytes, candidateBytes)
    }

    fun recordFailedAttempt(current: LockSettingsState, nowMillis: Long): LockSettingsState {
        val nextCount = current.failedAttempts + 1
        val shouldLockOut = nextCount >= MAX_ATTEMPTS
        val lockoutUntil = if (shouldLockOut) nowMillis + LOCKOUT_DURATION_MS else current.lockoutUntilMillis
        val storedCount = if (shouldLockOut) 0 else nextCount

        prefs.edit()
            .putInt(KEY_FAILED, storedCount)
            .putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
            .apply()

        return current.copy(
            failedAttempts = if (shouldLockOut) MAX_ATTEMPTS else nextCount,
            lockoutUntilMillis = lockoutUntil
        )
    }

    fun clearFailedAttempts(): LockSettingsState {
        prefs.edit()
            .putInt(KEY_FAILED, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        return loadState()
    }

    fun validateNewSecret(type: LockType, secret: String): String? {
        val trimmed = secret.trim()
        return when (type) {
            LockType.PIN -> {
                if (trimmed.length !in 4..6 || !trimmed.all { it.isDigit() }) {
                    "PIN must be 4 to 6 digits."
                } else null
            }
            LockType.PASSWORD -> {
                if (trimmed.length < 4) {
                    "Password must be at least 4 characters."
                } else null
            }
            LockType.PATTERN -> {
                val dots = trimmed.split("-").filter { it.isNotBlank() }
                if (dots.size < 4) {
                    "Connect at least 4 dots for your pattern."
                } else null
            }
        }
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 30_000L

        private const val PREFS_NAME = "reelcraft_admin_lock_prefs"
        private const val KEY_ENABLED = "lock_enabled"
        private const val KEY_TYPE = "lock_type"
        private const val KEY_SALT = "lock_salt_hex"
        private const val KEY_HASH = "lock_hash_hex"
        private const val KEY_FAILED = "lock_failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lock_lockout_until"

        fun computeSaltedSha256(saltHex: String, secret: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val input = "$saltHex::$secret".toByteArray(Charsets.UTF_8)
            return digest.digest(input).toHex()
        }

        private fun ByteArray.toHex(): String =
            joinToString(separator = "") { byte -> "%02x".format(byte) }

        private fun String.hexToBytesOrNull(): ByteArray? {
            if (length % 2 != 0) return null
            return runCatching {
                ByteArray(length / 2) { index ->
                    substring(index * 2, index * 2 + 2).toInt(16).toByte()
                }
            }.getOrNull()
        }
    }
}
