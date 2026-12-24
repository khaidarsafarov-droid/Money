package com.example.money.data.premium

import com.example.money.BuildConfig
import java.util.Base64

/**
 * Ed25519 public key used to verify offline license tokens.
 * Production builds inject [BuildConfig.LICENSE_PUBLIC_KEY] from
 * MONEY_LICENSE_PUBLIC_KEY; the bundled value is a development fallback only.
 */
object OfflineLicensePublicKey {
    const val DEV_PUBLIC_KEY_HEX =
        "ec5491fcc2fdb681b4127bb5f208d252b2b55f299c1293489c292da1b6f2e5d4"

    val isProductionKeyConfigured: Boolean = BuildConfig.LICENSE_PUBLIC_KEY_PRODUCTION

    val BYTES: ByteArray = decode(BuildConfig.LICENSE_PUBLIC_KEY)

    fun decode(value: String): ByteArray {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return hexToBytes(DEV_PUBLIC_KEY_HEX)
        if (trimmed.length == 64 && trimmed.all { it.isHexDigit() }) {
            return hexToBytes(trimmed)
        }
        val decoded = runCatching { Base64.getDecoder().decode(trimmed) }.getOrNull()
        if (decoded != null && decoded.size == 32) return decoded
        val urlDecoded = runCatching { Base64.getUrlDecoder().decode(trimmed) }.getOrNull()
        if (urlDecoded != null && urlDecoded.size == 32) return urlDecoded
        return hexToBytes(DEV_PUBLIC_KEY_HEX)
    }

    fun hexToBytes(hex: String): ByteArray =
        hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun Char.isHexDigit(): Boolean =
        this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
}
