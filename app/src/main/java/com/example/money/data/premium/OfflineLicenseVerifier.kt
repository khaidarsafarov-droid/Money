package com.example.money.data.premium

import com.example.money.domain.premium.OfflineLicensePayload
import com.example.money.domain.premium.OfflineLicenseResult
import com.example.money.domain.premium.SubscriptionPlan
import java.util.Base64
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.json.JSONObject

class OfflineLicenseVerifier(
    private val publicKey: ByteArray = OfflineLicensePublicKey.BYTES,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val isKeyConfigured: Boolean
        get() = publicKey.size == OfflineLicensePublicKey.KEY_LENGTH_BYTES

    fun verify(rawKey: String): OfflineLicenseResult {
        if (!isKeyConfigured) {
            return OfflineLicenseResult.Invalid(REASON_UNAVAILABLE)
        }
        val token = rawKey.trim()
        val parts = token.split('.')
        if (parts.size != 3 || parts[0] != PREFIX) {
            return OfflineLicenseResult.Invalid("malformed")
        }
        val payloadBytes = decode(parts[1]) ?: return OfflineLicenseResult.Invalid("payload")
        val signature = decode(parts[2]) ?: return OfflineLicenseResult.Invalid("signature")
        if (signature.size != 64) return OfflineLicenseResult.Invalid("signature")
        if (!verifySignature(payloadBytes, signature)) {
            return OfflineLicenseResult.Invalid("tampered")
        }
        val payload = parsePayload(payloadBytes) ?: return OfflineLicenseResult.Invalid("payload")
        val expires = payload.expiresAtEpochMillis
        if (expires != null && clock() > expires) {
            return OfflineLicenseResult.Invalid("expired")
        }
        return OfflineLicenseResult.Valid(payload)
    }

    fun encodeForTests(payloadJson: String, signer: (ByteArray) -> ByteArray): String {
        val payload = payloadJson.toByteArray()
        val signature = signer(payload)
        return "$PREFIX.${encode(payload)}.${encode(signature)}"
    }

    private fun verifySignature(payload: ByteArray, signature: ByteArray): Boolean {
        return try {
            val verifier = Ed25519Signer()
            verifier.init(false, Ed25519PublicKeyParameters(publicKey, 0))
            verifier.update(payload, 0, payload.size)
            verifier.verifySignature(signature)
        } catch (_: Exception) {
            false
        }
    }

    private fun parsePayload(bytes: ByteArray): OfflineLicensePayload? {
        return try {
            val json = JSONObject(String(bytes))
            val plan = SubscriptionPlan.entries.firstOrNull { it.name == json.getString("plan") }
                ?: return null
            OfflineLicensePayload(
                version = json.optInt("v", 1),
                plan = plan,
                issuedAtEpochMillis = json.optLong("iat", 0L),
                expiresAtEpochMillis = if (json.has("exp") && !json.isNull("exp")) json.getLong("exp") else null,
                subject = json.optString("sub"),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun decode(value: String): ByteArray? =
        runCatching { Base64.getUrlDecoder().decode(value) }.getOrNull()

    private fun encode(value: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value)

    companion object {
        const val PREFIX = "MONEY1"
        const val REASON_UNAVAILABLE = "unavailable"
    }
}
