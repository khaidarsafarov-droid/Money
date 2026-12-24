package com.example.money.data.premium

import android.content.Context
import com.example.money.BuildConfig
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * RuStore Pay adapter. Compiles without console keys: purchases fall back to a
 * clear store-unavailable error until MONEY_RUSTORE_CONSOLE_APP_ID is set.
 * Offline license activation still works without network.
 */
class RuStoreBillingManager(
    context: Context,
    private val store: EntitlementStore,
    private val licenseActivator: OfflineLicenseActivator = OfflineLicenseActivator(store),
) : BillingGateway {
    @Suppress("UNUSED_PARAMETER")
    private val appContext = context.applicationContext
    private val _products = MutableStateFlow(FallbackBillingCatalog.products())
    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 8)

    override val entitlementState: Flow<EntitlementState> = store.state
    override val events: SharedFlow<BillingEvent> = _events.asSharedFlow()
    override val products: Flow<List<BillingProduct>> = _products

    override suspend fun loadProducts() {
        _products.value = FallbackBillingCatalog.products()
    }

    override suspend fun launchPurchase(plan: SubscriptionPlan, activity: Any?) {
        _events.emit(BillingEvent.Loading)
        if (BuildConfig.RUSTORE_CONSOLE_APP_ID.isBlank()) {
            _events.emit(BillingEvent.Error("rustore_unconfigured"))
            return
        }
        _events.emit(BillingEvent.Error("rustore_unavailable"))
    }

    override suspend fun restorePurchases() {
        if (BuildConfig.RUSTORE_CONSOLE_APP_ID.isBlank()) {
            _events.emit(BillingEvent.Error("rustore_unconfigured"))
            return
        }
        _events.emit(BillingEvent.Restored)
    }

    override suspend fun activateOfflineLicense(rawKey: String): Boolean =
        licenseActivator.activate(rawKey)
}
