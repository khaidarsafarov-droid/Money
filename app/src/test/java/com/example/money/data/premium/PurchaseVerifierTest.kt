package com.example.money.data.premium

import com.example.money.domain.premium.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseVerifierTest {

    private val verifier = LocalPurchaseVerifier()

    @Test
    fun acceptsKnownPurchasedPremiumProduct() {
        val result = verifier.verifyPurchase(
            VerifiedPurchaseInput(
                productIds = listOf("money_premium_yearly"),
                purchaseToken = "token-1",
                purchaseTimeEpochMs = 1_700_000_000_000L,
                purchased = true,
            ),
        )
        assertTrue(result is PurchaseVerificationResult.Verified)
        assertEquals(SubscriptionPlan.YEARLY, (result as PurchaseVerificationResult.Verified).plan)
    }

    @Test
    fun rejectsUnknownOrUnpaidPurchases() {
        assertTrue(
            verifier.verifyPurchase(
                VerifiedPurchaseInput(listOf("other"), "token", 1L, purchased = true),
            ) is PurchaseVerificationResult.Rejected,
        )
        assertTrue(
            verifier.verifyPurchase(
                VerifiedPurchaseInput(
                    listOf("money_premium_lifetime"),
                    "token",
                    1L,
                    purchased = false,
                ),
            ) is PurchaseVerificationResult.Rejected,
        )
    }
}
