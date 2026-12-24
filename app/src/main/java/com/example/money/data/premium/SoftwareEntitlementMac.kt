package com.example.money.data.premium

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class SoftwareEntitlementMac(
    secret: ByteArray,
) : EntitlementMac {
    private val key = SecretKeySpec(secret.copyOf(), HMAC_ALG)

    override fun sign(payload: ByteArray): ByteArray {
        val mac = Mac.getInstance(HMAC_ALG)
        mac.init(key)
        return mac.doFinal(payload)
    }

    override fun verify(payload: ByteArray, mac: ByteArray): Boolean =
        sign(payload).contentEquals(mac)

    companion object {
        const val HMAC_ALG = "HmacSHA256"
        val TEST_SECRET: ByteArray = "money-entitlement-test-secret".toByteArray()
    }
}
