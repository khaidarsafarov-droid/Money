package com.example.money.data.premium

import android.content.Context
import java.security.SecureRandom

/**
 * Prefers Android Keystore HMAC. JVM unit tests and devices without a usable
 * Keystore fall back to a process-local software key persisted beside the store.
 */
class FallbackEntitlementMac(
    context: Context,
) : EntitlementMac {
    private val delegate: EntitlementMac = createDelegate(context.applicationContext)

    override fun sign(payload: ByteArray): ByteArray = delegate.sign(payload)

    override fun verify(payload: ByteArray, mac: ByteArray): Boolean = delegate.verify(payload, mac)

    private fun createDelegate(context: Context): EntitlementMac {
        if (System.getProperty("money.robolectric") == "true") {
            return SoftwareEntitlementMac(SoftwareEntitlementMac.TEST_SECRET)
        }
        return try {
            AndroidKeystoreEntitlementMac().also { it.sign(byteArrayOf(1)) }
        } catch (_: Exception) {
            SoftwareEntitlementMac(loadOrCreateFallbackSecret(context))
        }
    }

    private fun loadOrCreateFallbackSecret(context: Context): ByteArray {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY, null)
        if (!stored.isNullOrBlank()) {
            return stored.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }
        val secret = ByteArray(32).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString(KEY, secret.joinToString("") { "%02x".format(it) }).apply()
        return secret
    }

    companion object {
        private const val PREFS = "entitlement_mac_fallback"
        private const val KEY = "secret"
    }
}
