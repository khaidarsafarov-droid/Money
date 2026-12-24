package com.example.money.data.premium

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

class GooglePlayBillingManager(
    context: Context,
    private val store: EntitlementStore,
    private val scope: CoroutineScope,
    private val licenseActivator: OfflineLicenseActivator = OfflineLicenseActivator(store),
) : BillingGateway, PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val productDetails = mutableMapOf<String, ProductDetails>()
    private val _products = MutableStateFlow(FallbackBillingCatalog.products())
    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 8)

    override val entitlementState: Flow<EntitlementState> = store.state
    override val events: SharedFlow<BillingEvent> = _events.asSharedFlow()
    override val products: Flow<List<BillingProduct>> = _products

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build(),
        )
        .build()

    init {
        scope.launch {
            connect()
            restorePurchases()
        }
    }

    override suspend fun loadProducts() {
        if (!connect()) {
            _products.value = FallbackBillingCatalog.products()
            return
        }
        val loaded = mutableListOf<BillingProduct>()
        loaded += query(SubscriptionPlan.MONTHLY, BillingClient.ProductType.SUBS)
        loaded += query(SubscriptionPlan.YEARLY, BillingClient.ProductType.SUBS)
        loaded += query(SubscriptionPlan.LIFETIME, BillingClient.ProductType.INAPP)
        _products.value = if (loaded.isEmpty()) FallbackBillingCatalog.products() else loaded
    }

    override suspend fun launchPurchase(plan: SubscriptionPlan, activity: Any?) {
        val host = activity as? Activity
        if (host == null) {
            _events.emit(BillingEvent.Error("missing_activity"))
            return
        }
        _events.emit(BillingEvent.Loading)
        if (!connect()) {
            _events.emit(BillingEvent.Error("network"))
            return
        }
        if (productDetails[plan.productId] == null) loadProducts()
        val details = productDetails[plan.productId]
        if (details == null) {
            _events.emit(BillingEvent.Error("product_unavailable"))
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (plan.isSubscription) {
            val token = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (token.isNullOrBlank()) {
                _events.emit(BillingEvent.Error("offer_unavailable"))
                return
            }
            productParams.setOfferToken(token)
        }
        val result = billingClient.launchBillingFlow(
            host,
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParams.build()))
                .build(),
        )
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _events.emit(BillingEvent.Error(result.debugMessage.ifBlank { "purchase_failed" }))
        }
    }

    override suspend fun restorePurchases() {
        if (!connect()) {
            _events.emit(BillingEvent.Error("network"))
            return
        }
        val purchases = mutableListOf<Purchase>()
        purchases += queryPurchases(BillingClient.ProductType.SUBS)
        purchases += queryPurchases(BillingClient.ProductType.INAPP)
        applyPurchases(purchases, restored = true)
    }

    override suspend fun activateOfflineLicense(rawKey: String): Boolean =
        licenseActivator.activate(rawKey)

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        scope.launch {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> applyPurchases(purchases.orEmpty(), restored = false)
                BillingClient.BillingResponseCode.USER_CANCELED -> _events.emit(BillingEvent.Canceled)
                else -> _events.emit(BillingEvent.Error(result.debugMessage.ifBlank { "purchase_failed" }))
            }
        }
    }

    private suspend fun applyPurchases(purchases: List<Purchase>, restored: Boolean) {
        val pending = purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        val owned = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        owned.forEach { purchase ->
            if (!purchase.isAcknowledged) {
                billingClient.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build(),
                )
            }
        }
        val plan = owned.flatMap { it.products }
            .mapNotNull(SubscriptionPlan::fromProductId)
            .maxByOrNull { planRank(it) }
        if (plan != null) {
            val current = store.current()
            store.saveVerified(
                EntitlementState(
                    isPremium = true,
                    activePlan = plan,
                    source = EntitlementSource.GOOGLE_PLAY,
                    expiresAtEpochMillis = if (plan.isSubscription) {
                        System.currentTimeMillis() + defaultPeriodMs(plan)
                    } else {
                        null
                    },
                    lastVerifiedAtEpochMillis = System.currentTimeMillis(),
                    freePdfXlsxExportsUsed = current.freePdfXlsxExportsUsed,
                    freeReceiptsUsed = current.freeReceiptsUsed,
                    offlineLicensePayload = current.offlineLicensePayload,
                ),
            )
            _events.emit(if (restored) BillingEvent.Restored else BillingEvent.Purchased)
        } else if (pending) {
            _events.emit(BillingEvent.Pending)
        } else if (restored) {
            _events.emit(BillingEvent.Restored)
        }
    }

    private suspend fun query(plan: SubscriptionPlan, type: String): List<BillingProduct> {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(plan.productId)
                        .setProductType(type)
                        .build(),
                ),
            )
            .build()
        val result = billingClient.queryProductDetails(params)
        val details = result.productDetailsList.orEmpty().firstOrNull() ?: return emptyList()
        productDetails[plan.productId] = details
        val price = if (plan.isSubscription) {
            details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.pricingPhases
                ?.pricingPhaseList
                ?.lastOrNull()
                ?.formattedPrice
        } else {
            details.oneTimePurchaseOfferDetails?.formattedPrice
        } ?: FallbackBillingCatalog.products().first { it.plan == plan }.formattedPrice
        return listOf(BillingProduct(plan, details.title, price))
    }

    private suspend fun queryPurchases(type: String): List<Purchase> {
        val result = billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(type).build(),
        )
        return result.purchasesList
    }

    private suspend fun connect(): Boolean {
        if (billingClient.isReady) return true
        return suspendCancellableCoroutine { continuation ->
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) {
                        continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }

    private fun planRank(plan: SubscriptionPlan): Int = when (plan) {
        SubscriptionPlan.LIFETIME -> 3
        SubscriptionPlan.YEARLY -> 2
        SubscriptionPlan.MONTHLY -> 1
    }

    private fun defaultPeriodMs(plan: SubscriptionPlan): Long = when (plan) {
        SubscriptionPlan.MONTHLY -> 31L * 24 * 60 * 60 * 1000
        SubscriptionPlan.YEARLY -> 366L * 24 * 60 * 60 * 1000
        SubscriptionPlan.LIFETIME -> 0L
    }
}
