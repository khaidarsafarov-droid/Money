package com.example.money.data.premium

/**
 * Ed25519 public key used to verify offline license tokens.
 * Replace this value with the production public key before shipping licenses.
 */
object OfflineLicensePublicKey {
    val BYTES: ByteArray = hexToBytes(
        "ec5491fcc2fdb681b4127bb5f208d252b2b55f299c1293489c292da1b6f2e5d4",
    )

    fun hexToBytes(hex: String): ByteArray =
        hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
