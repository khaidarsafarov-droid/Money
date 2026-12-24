package com.example.money.data.premium

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.PremiumLimits
import com.example.money.domain.premium.SubscriptionPlan
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class EntitlementStoreTest {

    @Test
    fun hmacDetectsTamperedPremiumFlag() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mac = SoftwareEntitlementMac(SoftwareEntitlementMac.TEST_SECRET)
        var now = 1_000_000L
        val store = EntitlementStore(context, mac) { now }
        store.saveVerified(
            EntitlementState(
                isPremium = true,
                activePlan = SubscriptionPlan.MONTHLY,
                source = EntitlementSource.GOOGLE_PLAY,
                expiresAtEpochMillis = now + 10_000L,
            ),
        )
        assertTrue(store.current().isPremium)
        store.overwriteHmacForTests("dGFtcGVy")
        val tampered = store.current()
        assertFalse(tampered.integrityOk)
        assertFalse(tampered.isPremium)
    }

    @Test
    fun subscriptionKeepsFourteenDayOfflineGrace() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mac = SoftwareEntitlementMac(SoftwareEntitlementMac.TEST_SECRET)
        var now = 10_000_000L
        val store = EntitlementStore(context, mac) { now }
        store.save(
            EntitlementState(
                isPremium = true,
                activePlan = SubscriptionPlan.YEARLY,
                source = EntitlementSource.GOOGLE_PLAY,
                expiresAtEpochMillis = now - 1_000L,
                lastVerifiedAtEpochMillis = now,
            ),
        )
        now += PremiumLimits.OFFLINE_GRACE_MS - 1_000L
        assertTrue(store.effectivePremium(store.current()))
        now += 2_000L
        assertFalse(store.effectivePremium(store.current()))
    }
}
