package com.example.money.data.premium

import com.example.money.domain.premium.SubscriptionPlan

data class VerifiedPurchaseInput(
    val productIds: List<String>,
    val purchaseToken: String,
    val purchaseTimeEpochMs: Long,
    val purchased: Boolean,
    val acknowledged: Boolean = false,
    val packageName: String = "",
    val originalJson: String = "",
    val signature: String = "",
)

sealed class PurchaseVerificationResult {
    data class Verified(
        val plan: SubscriptionPlan,
        val purchaseToken: String,
        val purchaseTimeEpochMs: Long,
    ) : PurchaseVerificationResult()

    data class Rejected(val reason: String) : PurchaseVerificationResult()
}

fun interface PurchaseVerifier {
    fun verifyPurchase(purchase: VerifiedPurchaseInput): PurchaseVerificationResult
}

/**
 * Offline/direct store validation used until a backend verifier is plugged in.
 * A remote implementation can replace this without rewriting billing managers.
 */
class LocalPurchaseVerifier : PurchaseVerifier {
    override fun verifyPurchase(purchase: VerifiedPurchaseInput): PurchaseVerificationResult {
        if (!purchase.purchased) {
            return PurchaseVerificationResult.Rejected("not_purchased")
        }
        if (purchase.purchaseToken.isBlank()) {
            return PurchaseVerificationResult.Rejected("missing_token")
        }
        val plan = purchase.productIds
            .mapNotNull(SubscriptionPlan::fromProductId)
            .maxByOrNull { planRank(it) }
            ?: return PurchaseVerificationResult.Rejected("unknown_product")
        return PurchaseVerificationResult.Verified(
            plan = plan,
            purchaseToken = purchase.purchaseToken,
            purchaseTimeEpochMs = purchase.purchaseTimeEpochMs,
        )
    }

    private fun planRank(plan: SubscriptionPlan): Int = when (plan) {
        SubscriptionPlan.LIFETIME -> 3
        SubscriptionPlan.YEARLY -> 2
        SubscriptionPlan.MONTHLY -> 1
    }
}
