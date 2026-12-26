package com.example.money.data.premium

import com.example.money.domain.premium.OfflineLicenseResult
import com.example.money.domain.premium.SubscriptionPlan
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineLicenseVerifierTest {

    private val privateKey = Ed25519PrivateKeyParameters(ByteArray(32) { it.toByte() }, 0)
    private val publicKey = privateKey.generatePublicKey().encoded
    private val verifier = OfflineLicenseVerifier(publicKey) { 1_700_000_000_000L }

    @Test
    fun validKeyActivatesLifetimePlan() {
        val token = sign("""{"v":1,"plan":"LIFETIME","iat":1700000000000}""")
        val result = verifier.verify(token)
        assertTrue(result is OfflineLicenseResult.Valid)
        assertEquals(SubscriptionPlan.LIFETIME, (result as OfflineLicenseResult.Valid).payload.plan)
    }

    @Test
    fun corruptedKeyIsRejected() {
        val result = verifier.verify("MONEY1.not-a-payload.zzzz")
        assertTrue(result is OfflineLicenseResult.Invalid)
    }

    @Test
    fun tamperedSignatureIsRejected() {
        val token = sign("""{"v":1,"plan":"YEARLY","iat":1700000000000}""")
        val parts = token.split('.')
        val tampered = parts[0] + "." + parts[1] + "." + parts[2].dropLast(2) + "aa"
        val result = verifier.verify(tampered)
        assertTrue(result is OfflineLicenseResult.Invalid)
    }

    @Test
    fun releaseDecodeWithBlankKeyDoesNotFallbackToDevKey() {
        val releaseKey = OfflineLicensePublicKey.decode("", allowDevFallback = false)
        assertEquals(0, releaseKey.size)

        val releaseVerifier = OfflineLicenseVerifier(releaseKey) { 1_700_000_000_000L }
        assertFalse(releaseVerifier.isKeyConfigured)

        val token = sign("""{"v":1,"plan":"LIFETIME","iat":1700000000000}""")
        val result = releaseVerifier.verify(token)
        assertTrue(result is OfflineLicenseResult.Invalid)
        assertEquals(
            OfflineLicenseVerifier.REASON_UNAVAILABLE,
            (result as OfflineLicenseResult.Invalid).reason,
        )
    }

    @Test
    fun debugDecodeWithBlankKeyFallsBackToDevKey() {
        val debugKey = OfflineLicensePublicKey.decode("", allowDevFallback = true)
        assertEquals(OfflineLicensePublicKey.KEY_LENGTH_BYTES, debugKey.size)
        assertTrue(debugKey.contentEquals(OfflineLicensePublicKey.hexToBytes(OfflineLicensePublicKey.DEV_PUBLIC_KEY_HEX)))
    }

    private fun sign(payload: String): String {
        val bytes = payload.toByteArray()
        val signer = Ed25519Signer()
        signer.init(true, privateKey)
        signer.update(bytes, 0, bytes.size)
        val signature = signer.generateSignature()
        return verifier.encodeForTests(payload) { signature }
    }
}
