package com.example.money.data.premium

import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StorePurchaseExpiryTest {

    @Test
    fun preservesExpiryForTheSamePurchaseToken() {
        val current = EntitlementState(
            isPremium = true,
            activePlan = SubscriptionPlan.MONTHLY,
            source = EntitlementSource.GOOGLE_PLAY,
            expiresAtEpochMillis = 50_000L,
            purchaseToken = "same-token",
        )
        val expiry = StorePurchaseExpiry.resolveExpiresAt(
            plan = SubscriptionPlan.MONTHLY,
            purchaseToken = "same-token",
            purchaseTimeEpochMs = 1_000L,
            current = current,
            nowEpochMs = 90_000L,
        )
        assertEquals(50_000L, expiry)
    }

    @Test
    fun anchorsNewSubscriptionExpiryToPurchaseTime() {
        val expiry = StorePurchaseExpiry.resolveExpiresAt(
            plan = SubscriptionPlan.MONTHLY,
            purchaseToken = "new-token",
            purchaseTimeEpochMs = 10_000L,
            current = EntitlementState(),
            nowEpochMs = 99_000L,
        )
        assertEquals(10_000L + StorePurchaseExpiry.defaultPeriodMs(SubscriptionPlan.MONTHLY), expiry)
    }

    @Test
    fun lifetimeHasNoExpiry() {
        assertNull(
            StorePurchaseExpiry.resolveExpiresAt(
                plan = SubscriptionPlan.LIFETIME,
                purchaseToken = "life",
                purchaseTimeEpochMs = 10L,
                current = EntitlementState(),
                nowEpochMs = 20L,
            ),
        )
    }
}
