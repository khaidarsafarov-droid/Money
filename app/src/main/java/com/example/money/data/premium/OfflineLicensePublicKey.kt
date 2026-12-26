package com.example.money.data.premium

import com.example.money.BuildConfig
import java.util.Base64

/**
 * Ed25519 public key used to verify offline license tokens.
 * Production builds inject [BuildConfig.LICENSE_PUBLIC_KEY] from
 * MONEY_LICENSE_PUBLIC_KEY. Release builds never fall back to the bundled
 * development key.
 */
object OfflineLicensePublicKey {
    const val DEV_PUBLIC_KEY_HEX =
        "ec5491fcc2fdb681b4127bb5f208d252b2b55f299c1293489c292da1b6f2e5d4"

    const val KEY_LENGTH_BYTES = 32

    val isProductionKeyConfigured: Boolean = BuildConfig.LICENSE_PUBLIC_KEY_PRODUCTION

    val BYTES: ByteArray = decode(
        value = BuildConfig.LICENSE_PUBLIC_KEY,
        allowDevFallback = BuildConfig.DEBUG,
    )

    val isConfigured: Boolean
        get() = BYTES.size == KEY_LENGTH_BYTES

    fun decode(value: String, allowDevFallback: Boolean = BuildConfig.DEBUG): ByteArray {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return if (allowDevFallback) hexToBytes(DEV_PUBLIC_KEY_HEX) else ByteArray(0)
        }
        if (trimmed.length == 64 && trimmed.all { it.isHexDigit() }) {
            return hexToBytes(trimmed)
        }
        val decoded = runCatching { Base64.getDecoder().decode(trimmed) }.getOrNull()
        if (decoded != null && decoded.size == KEY_LENGTH_BYTES) return decoded
        val urlDecoded = runCatching { Base64.getUrlDecoder().decode(trimmed) }.getOrNull()
        if (urlDecoded != null && urlDecoded.size == KEY_LENGTH_BYTES) return urlDecoded
        return if (allowDevFallback) hexToBytes(DEV_PUBLIC_KEY_HEX) else ByteArray(0)
    }

    fun hexToBytes(hex: String): ByteArray =
        hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun Char.isHexDigit(): Boolean =
        this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
}
