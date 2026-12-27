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
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

class GooglePlayBillingManager(
    context: Context,
    private val store: EntitlementStore,
    private val scope: CoroutineScope,
    private val licenseActivator: OfflineLicenseActivator = OfflineLicenseActivator(store),
    private val purchaseVerifier: PurchaseVerifier = LocalPurchaseVerifier(),
    private val clock: () -> Long = System::currentTimeMillis,
) : BillingGateway, PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val productDetails = mutableMapOf<String, ProductDetails>()
    private val _products = MutableStateFlow(FallbackBillingCatalog.products())
    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 8)

    override val entitlementState: Flow<EntitlementState> = store.state
    override val events: SharedFlow<BillingEvent> = _events.asSharedFlow()
    override val products: Flow<List<BillingProduct>> = _products

    private val _isStoreBillingAvailable = MutableStateFlow(isPlayStoreInstalled())
    override val isStoreBillingAvailable: StateFlow<Boolean> = _isStoreBillingAvailable.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build(),
        )
        .enableAutoServiceReconnection()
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
            val token = PlayOfferSelector.select(details.toPlayOffers())?.offerToken
            if (token.isNullOrBlank()) {
                _events.emit(BillingEvent.Error("offer_unavailable"))
                return
            }
            productParams.setOfferToken(token)
        } else {
            details.selectedOneTimeOfferToken()?.let(productParams::setOfferToken)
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
        val subs = queryPurchases(BillingClient.ProductType.SUBS)
        val inapp = queryPurchases(BillingClient.ProductType.INAPP)
        val queriesSucceeded = subs.succeeded && inapp.succeeded
        if (!queriesSucceeded) {
            _events.emit(BillingEvent.Error("network"))
            return
        }
        applyPurchases(subs.purchases + inapp.purchases, restored = true, queriesSucceeded = true)
    }

    override suspend fun activateOfflineLicense(rawKey: String): Boolean =
        licenseActivator.activate(rawKey)

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        scope.launch {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> applyPurchases(
                    purchases.orEmpty(),
                    restored = false,
                    queriesSucceeded = true,
                )
                BillingClient.BillingResponseCode.USER_CANCELED -> _events.emit(BillingEvent.Canceled)
                else -> _events.emit(BillingEvent.Error(result.debugMessage.ifBlank { "purchase_failed" }))
            }
        }
    }

    private suspend fun applyPurchases(
        purchases: List<Purchase>,
        restored: Boolean,
        queriesSucceeded: Boolean,
    ) {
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
        val current = store.current()
        when (
            val action = PlayEntitlementReconciler.reconcile(
                owned = owned.map { it.toOwnedPurchase() },
                pending = pending,
                queriesSucceeded = queriesSucceeded,
                restored = restored,
                current = current,
                verifier = purchaseVerifier,
                nowEpochMs = clock(),
            )
        ) {
            is PlayReconcileAction.Grant -> {
                store.saveVerified(action.state)
                _events.emit(if (restored) BillingEvent.Restored else BillingEvent.Purchased)
            }
            PlayReconcileAction.ClearGooglePlay -> {
                store.clearPremiumKeepingCounters()
                _events.emit(BillingEvent.Restored)
            }
            PlayReconcileAction.Pending -> _events.emit(BillingEvent.Pending)
            PlayReconcileAction.Keep -> if (restored) _events.emit(BillingEvent.Restored)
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
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return emptyList()
        }
        val details = result.productDetailsList
            .orEmpty()
            .firstOrNull { it.productId == plan.productId }
            ?: return emptyList()
        productDetails[plan.productId] = details
        val selectedOffer = PlayOfferSelector.select(details.toPlayOffers())
        val price = if (plan.isSubscription) {
            details.subscriptionOfferDetails
                ?.firstOrNull { it.offerToken == selectedOffer?.offerToken }
                ?.pricingPhases
                ?.pricingPhaseList
                ?.lastOrNull { it.priceAmountMicros > 0L }
                ?.formattedPrice
                ?: details.subscriptionOfferDetails
                    ?.firstOrNull { it.offerToken == selectedOffer?.offerToken }
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.lastOrNull()
                    ?.formattedPrice
        } else {
            details.formattedOneTimePrice()
        } ?: FallbackBillingCatalog.products().first { it.plan == plan }.formattedPrice
        return listOf(BillingProduct(plan, details.title, price, selectedOffer?.offerToken))
    }

    private suspend fun queryPurchases(type: String): QueryPurchasesOutcome {
        val result = billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(type).build(),
        )
        val succeeded = result.billingResult.responseCode == BillingClient.BillingResponseCode.OK
        return QueryPurchasesOutcome(succeeded, if (succeeded) result.purchasesList else emptyList())
    }

    private fun updateStoreBillingAvailability(responseCode: Int) {
        when (responseCode) {
            BillingClient.BillingResponseCode.OK ->
                _isStoreBillingAvailable.value = isPlayStoreInstalled()
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED,
            -> _isStoreBillingAvailable.value = false
            // SERVICE_UNAVAILABLE / NETWORK_ERROR and similar are transient and
            // must not flip the flag (e.g. while the device is offline).
        }
    }

    private fun isPlayStoreInstalled(): Boolean = runCatching {
        @Suppress("DEPRECATION")
        appContext.packageManager.getPackageInfo(PLAY_STORE_PACKAGE, 0)
        true
    }.getOrDefault(false)

    private suspend fun connect(): Boolean {
        if (!isPlayStoreInstalled()) {
            _isStoreBillingAvailable.value = false
            return false
        }
        if (billingClient.isReady) {
            _isStoreBillingAvailable.value = true
            return true
        }
        return suspendCancellableCoroutine { continuation ->
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    updateStoreBillingAvailability(result.responseCode)
                    if (continuation.isActive) {
                        continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }

    private companion object {
        const val PLAY_STORE_PACKAGE = "com.android.vending"
    }

    private data class QueryPurchasesOutcome(
        val succeeded: Boolean,
        val purchases: List<Purchase>,
    )
}

private fun ProductDetails.toPlayOffers(): List<PlaySubscriptionOffer> =
    subscriptionOfferDetails.orEmpty().map { offer ->
        PlaySubscriptionOffer(
            offerToken = offer.offerToken,
            offerId = offer.offerId,
            pricingPhases = offer.pricingPhases.pricingPhaseList.map { phase ->
                PlayPricingPhase(phase.priceAmountMicros)
            },
        )
    }

private fun ProductDetails.formattedOneTimePrice(): String? =
    oneTimePurchaseOfferDetails?.formattedPrice
        ?: oneTimePurchaseOfferDetailsList
            ?.firstOrNull { !it.formattedPrice.isNullOrBlank() }
            ?.formattedPrice

private fun ProductDetails.selectedOneTimeOfferToken(): String? =
    oneTimePurchaseOfferDetails?.offerToken
        ?: oneTimePurchaseOfferDetailsList
            ?.firstOrNull { !it.offerToken.isNullOrBlank() }
            ?.offerToken

private fun Purchase.toOwnedPurchase(): PlayOwnedPurchase = PlayOwnedPurchase(
    productIds = products,
    purchaseToken = purchaseToken,
    purchaseTimeEpochMs = purchaseTime,
    purchased = purchaseState == Purchase.PurchaseState.PURCHASED,
    pending = purchaseState == Purchase.PurchaseState.PENDING,
    acknowledged = isAcknowledged,
)
