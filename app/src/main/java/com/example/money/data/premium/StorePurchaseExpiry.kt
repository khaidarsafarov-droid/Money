package com.example.money.data.premium

import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan

object StorePurchaseExpiry {
    fun defaultPeriodMs(plan: SubscriptionPlan): Long = when (plan) {
        SubscriptionPlan.MONTHLY -> 31L * 24 * 60 * 60 * 1000
        SubscriptionPlan.YEARLY -> 366L * 24 * 60 * 60 * 1000
        SubscriptionPlan.LIFETIME -> 0L
    }

    /**
     * Keep a previously stored expiry for the same purchase token so relaunching
     * the app cannot slide the local subscription window forward. New tokens are
     * anchored to [purchaseTimeEpochMs], never to "now".
     */
    fun resolveExpiresAt(
        plan: SubscriptionPlan,
        purchaseToken: String,
        purchaseTimeEpochMs: Long,
        current: EntitlementState,
        nowEpochMs: Long,
    ): Long? {
        if (!plan.isSubscription) return null
        if (
            current.purchaseToken.isNotBlank() &&
            current.purchaseToken == purchaseToken &&
            current.expiresAtEpochMillis != null
        ) {
            return current.expiresAtEpochMillis
        }
        val anchor = purchaseTimeEpochMs.takeIf { it > 0L } ?: nowEpochMs
        return anchor + defaultPeriodMs(plan)
    }
}
