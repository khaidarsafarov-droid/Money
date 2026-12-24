package com.example.money.data.premium

import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan

data class PlayOwnedPurchase(
    val productIds: List<String>,
    val purchaseToken: String,
    val purchaseTimeEpochMs: Long,
    val purchased: Boolean,
    val pending: Boolean,
    val acknowledged: Boolean,
)

sealed class PlayReconcileAction {
    data class Grant(val state: EntitlementState) : PlayReconcileAction()
    data object ClearGooglePlay : PlayReconcileAction()
    data object Keep : PlayReconcileAction()
    data object Pending : PlayReconcileAction()
}

object PlayEntitlementReconciler {
    fun reconcile(
        owned: List<PlayOwnedPurchase>,
        pending: Boolean,
        queriesSucceeded: Boolean,
        restored: Boolean,
        current: EntitlementState,
        verifier: PurchaseVerifier,
        nowEpochMs: Long,
    ): PlayReconcileAction {
        val verified = owned.mapNotNull { purchase ->
            val result = verifier.verifyPurchase(
                VerifiedPurchaseInput(
                    productIds = purchase.productIds,
                    purchaseToken = purchase.purchaseToken,
                    purchaseTimeEpochMs = purchase.purchaseTimeEpochMs,
                    purchased = purchase.purchased,
                    acknowledged = purchase.acknowledged,
                ),
            )
            (result as? PurchaseVerificationResult.Verified)?.let { it to purchase }
        }
        val best = verified.maxByOrNull { planRank(it.first.plan) }
        if (best != null) {
            val (verification, purchase) = best
            return PlayReconcileAction.Grant(
                EntitlementState(
                    isPremium = true,
                    activePlan = verification.plan,
                    source = EntitlementSource.GOOGLE_PLAY,
                    expiresAtEpochMillis = StorePurchaseExpiry.resolveExpiresAt(
                        plan = verification.plan,
                        purchaseToken = verification.purchaseToken,
                        purchaseTimeEpochMs = purchase.purchaseTimeEpochMs,
                        current = current,
                        nowEpochMs = nowEpochMs,
                    ),
                    lastVerifiedAtEpochMillis = nowEpochMs,
                    freePdfXlsxExportsUsed = current.freePdfXlsxExportsUsed,
                    freeReceiptsUsed = current.freeReceiptsUsed,
                    offlineLicensePayload = current.offlineLicensePayload,
                    purchaseToken = verification.purchaseToken,
                ),
            )
        }
        if (pending) return PlayReconcileAction.Pending
        if (
            restored &&
            queriesSucceeded &&
            current.source == EntitlementSource.GOOGLE_PLAY
        ) {
            return PlayReconcileAction.ClearGooglePlay
        }
        return PlayReconcileAction.Keep
    }

    private fun planRank(plan: SubscriptionPlan): Int = when (plan) {
        SubscriptionPlan.LIFETIME -> 3
        SubscriptionPlan.YEARLY -> 2
        SubscriptionPlan.MONTHLY -> 1
    }
}
