package com.example.money.data.premium

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLockMode {
    OFF,
    ENTIRE_APP,
    BUSINESS_MODE,
}

data class AppLockSettings(
    val mode: AppLockMode = AppLockMode.OFF,
    val biometricEnabled: Boolean = false,
    val pinSet: Boolean = false,
)

class AppLockStore(
    context: Context,
) {
    private val prefs: SharedPreferences = createPrefs(context.applicationContext)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppLockSettings> = _settings.asStateFlow()

    fun current(): AppLockSettings = _settings.value

    fun setMode(mode: AppLockMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _settings.value = read()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
        _settings.value = read()
    }

    fun setPin(pin: String) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString(KEY_SALT, salt.toHex())
            .putString(KEY_HASH, hash(pin, salt))
            .apply()
        _settings.value = read()
    }

    fun verifyPin(pin: String): Boolean {
        val saltHex = prefs.getString(KEY_SALT, null) ?: return false
        val expected = prefs.getString(KEY_HASH, null) ?: return false
        val salt = runCatching { saltHex.fromHex() }.getOrNull() ?: return false
        if (expected.startsWith(PBKDF2_V1_PREFIX)) {
            val candidate = hash(pin, salt)
            return constantTimeEquals(candidate, expected)
        }
        val legacyCandidate = legacySha256Hash(pin, salt)
        val matched = constantTimeEquals(legacyCandidate, expected)
        if (matched) {
            // Transparently upgrade legacy SHA-256 PIN hashes to PBKDF2 on successful unlock.
            setPin(pin)
        }
        return matched
    }

    fun clearLock() {
        prefs.edit().clear().apply()
        _settings.value = read()
    }

    private fun read(): AppLockSettings = AppLockSettings(
        mode = prefs.getString(KEY_MODE, AppLockMode.OFF.name)
            ?.let { name -> AppLockMode.entries.firstOrNull { it.name == name } }
            ?: AppLockMode.OFF,
        biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC, false),
        pinSet = !prefs.getString(KEY_HASH, null).isNullOrBlank(),
    )

    private fun createPrefs(context: Context): SharedPreferences {
        if (System.getProperty("money.robolectric") == "true") {
            return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (_: Exception) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    companion object {
        const val PREFS = "app_lock_store"
        const val PBKDF2_V1_PREFIX = "pbkdf2_v1:"
        const val PBKDF2_ITERATIONS = 100_000
        private const val PBKDF2_KEY_BITS = 256
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val SALT_BYTES = 16

        private const val KEY_MODE = "mode"
        private const val KEY_BIOMETRIC = "biometric"
        private const val KEY_SALT = "pin_salt"
        private const val KEY_HASH = "pin_hash"

        fun hash(pin: String, salt: ByteArray): String {
            val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
            val derived = try {
                SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
            return PBKDF2_V1_PREFIX + derived.toHex()
        }

        fun legacySha256Hash(pin: String, salt: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.update(pin.toByteArray())
            return digest.digest().toHex()
        }

        private fun constantTimeEquals(a: String, b: String): Boolean =
            MessageDigest.isEqual(
                a.toByteArray(Charsets.UTF_8),
                b.toByteArray(Charsets.UTF_8),
            )

        private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

        private fun String.fromHex(): ByteArray =
            chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}
