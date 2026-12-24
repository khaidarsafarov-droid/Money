package com.example.money.data.premium

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.money.domain.premium.SubscriptionPlan
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class RuStoreBillingManagerTest {

    @Test
    fun unconfiguredConsoleIdFallsBackWithoutCallingPaySdk() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = EntitlementStore(context, SoftwareEntitlementMac(SoftwareEntitlementMac.TEST_SECRET))
        val manager = RuStoreBillingManager(context, store)
        val event = async(start = CoroutineStart.UNDISPATCHED) {
            manager.events.first { it is BillingEvent.Error }
        }
        manager.launchPurchase(SubscriptionPlan.YEARLY, activity = null)
        val emitted = event.await()
        assertTrue(emitted is BillingEvent.Error)
        assertEquals("rustore_unconfigured", (emitted as BillingEvent.Error).message)
    }

    @Test
    fun restoreWithoutConsoleIdReportsUnconfigured() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = EntitlementStore(context, SoftwareEntitlementMac(SoftwareEntitlementMac.TEST_SECRET))
        val manager = RuStoreBillingManager(context, store)
        val event = async(start = CoroutineStart.UNDISPATCHED) {
            manager.events.first { it is BillingEvent.Error }
        }
        manager.restorePurchases()
        val emitted = event.await()
        assertTrue(emitted is BillingEvent.Error)
        assertEquals("rustore_unconfigured", (emitted as BillingEvent.Error).message)
    }
}
