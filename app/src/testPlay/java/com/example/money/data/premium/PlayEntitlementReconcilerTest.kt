package com.example.money.data.premium

import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayEntitlementReconcilerTest {

    private val verifier = LocalPurchaseVerifier()

    @Test
    fun restoreClearsExpiredGooglePlayEntitlementOnly() {
        val current = EntitlementState(
            isPremium = true,
            activePlan = SubscriptionPlan.MONTHLY,
            source = EntitlementSource.GOOGLE_PLAY,
            purchaseToken = "old",
        )
        val action = PlayEntitlementReconciler.reconcile(
            owned = emptyList(),
            pending = false,
            queriesSucceeded = true,
            restored = true,
            current = current,
            verifier = verifier,
            nowEpochMs = 10L,
        )
        assertEquals(PlayReconcileAction.ClearGooglePlay, action)
    }

    @Test
    fun restoreNeverClearsOfflineLicenseOrRuStore() {
        val offline = EntitlementState(
            isPremium = true,
            activePlan = SubscriptionPlan.LIFETIME,
            source = EntitlementSource.OFFLINE_LICENSE,
        )
        val rustore = offline.copy(source = EntitlementSource.RUSTORE)
        assertEquals(
            PlayReconcileAction.Keep,
            PlayEntitlementReconciler.reconcile(
                owned = emptyList(),
                pending = false,
                queriesSucceeded = true,
                restored = true,
                current = offline,
                verifier = verifier,
                nowEpochMs = 10L,
            ),
        )
        assertEquals(
            PlayReconcileAction.Keep,
            PlayEntitlementReconciler.reconcile(
                owned = emptyList(),
                pending = false,
                queriesSucceeded = true,
                restored = true,
                current = rustore,
                verifier = verifier,
                nowEpochMs = 10L,
            ),
        )
    }

    @Test
    fun failedQueriesDoNotClearPremium() {
        val current = EntitlementState(
            isPremium = true,
            activePlan = SubscriptionPlan.YEARLY,
            source = EntitlementSource.GOOGLE_PLAY,
        )
        assertEquals(
            PlayReconcileAction.Keep,
            PlayEntitlementReconciler.reconcile(
                owned = emptyList(),
                pending = false,
                queriesSucceeded = false,
                restored = true,
                current = current,
                verifier = verifier,
                nowEpochMs = 10L,
            ),
        )
    }

    @Test
    fun grantPreservesExpiryForSameToken() {
        val current = EntitlementState(
            isPremium = true,
            activePlan = SubscriptionPlan.MONTHLY,
            source = EntitlementSource.GOOGLE_PLAY,
            expiresAtEpochMillis = 123_000L,
            purchaseToken = "token-1",
        )
        val action = PlayEntitlementReconciler.reconcile(
            owned = listOf(
                PlayOwnedPurchase(
                    productIds = listOf("money_premium_monthly"),
                    purchaseToken = "token-1",
                    purchaseTimeEpochMs = 1_000L,
                    purchased = true,
                    pending = false,
                    acknowledged = true,
                ),
            ),
            pending = false,
            queriesSucceeded = true,
            restored = true,
            current = current,
            verifier = verifier,
            nowEpochMs = 50_000L,
        )
        assertTrue(action is PlayReconcileAction.Grant)
        assertEquals(123_000L, (action as PlayReconcileAction.Grant).state.expiresAtEpochMillis)
        assertEquals("token-1", action.state.purchaseToken)
    }
}
