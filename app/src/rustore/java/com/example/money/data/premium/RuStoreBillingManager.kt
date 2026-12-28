package com.example.money.data.premium

import android.content.Context
import com.example.money.BuildConfig
import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import ru.rustore.sdk.core.tasks.Task
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.model.AcknowledgementState
import ru.rustore.sdk.pay.model.PreferredPurchaseType
import ru.rustore.sdk.pay.model.ProductId
import ru.rustore.sdk.pay.model.ProductPurchase
import ru.rustore.sdk.pay.model.ProductPurchaseParams
import ru.rustore.sdk.pay.model.ProductPurchaseResult
import ru.rustore.sdk.pay.model.ProductPurchaseStatus
import ru.rustore.sdk.pay.model.Purchase
import ru.rustore.sdk.pay.model.PurchaseType
import ru.rustore.sdk.pay.model.RuStorePaymentException
import ru.rustore.sdk.pay.model.SdkTheme
import ru.rustore.sdk.pay.model.SubscriptionPurchase
import ru.rustore.sdk.pay.model.SubscriptionPurchaseStatus

/**
 * RuStore Pay adapter. Compiles without console keys: purchases fall back to a
 * clear store-unavailable error until MONEY_RUSTORE_CONSOLE_APP_ID is set.
 * Offline license activation still works without network.
 */
class RuStoreBillingManager(
    context: Context,
    private val store: EntitlementStore,
    private val licenseActivator: OfflineLicenseActivator = OfflineLicenseActivator(store),
    private val purchaseVerifier: PurchaseVerifier = LocalPurchaseVerifier(),
    private val clock: () -> Long = System::currentTimeMillis,
) : BillingGateway {
    @Suppress("UNUSED_PARAMETER")
    private val appContext = context.applicationContext
    private val _products = MutableStateFlow(FallbackBillingCatalog.products())
    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 8)

    override val entitlementState: Flow<EntitlementState> = store.state
    override val events: SharedFlow<BillingEvent> = _events.asSharedFlow()
    override val products: Flow<List<BillingProduct>> = _products

    private val configured: Boolean
        get() = BuildConfig.RUSTORE_CONSOLE_APP_ID.isNotBlank()

    override suspend fun loadProducts() {
        if (!configured) {
            _products.value = FallbackBillingCatalog.products()
            return
        }
        val loaded = runCatching {
            RuStorePayClient.instance.getProductInteractor()
                .getProducts(
                    listOf(ProductId(SubscriptionPlan.LIFETIME.productId)),
                )
                .await()
                .mapNotNull { product ->
                    val plan = SubscriptionPlan.fromProductId(product.productId.value) ?: return@mapNotNull null
                    BillingProduct(
                        plan = plan,
                        title = product.title.value,
                        formattedPrice = product.amountLabel.value,
                        isLivePrice = true,
                    )
                }
        }.getOrDefault(emptyList())
        _products.value = loaded.ifEmpty { FallbackBillingCatalog.products() }
    }

    override suspend fun launchPurchase(plan: SubscriptionPlan, activity: Any?) {
        _events.emit(BillingEvent.Loading)
        if (!configured) {
            _events.emit(BillingEvent.Error("rustore_unconfigured"))
            return
        }
        if (BuildConfig.RUSTORE_DEEPLINK_SCHEME.isBlank()) {
            _events.emit(BillingEvent.Error("rustore_unconfigured"))
            return
        }
        try {
            val result = RuStorePayClient.instance.getPurchaseInteractor()
                .purchase(
                    params = ProductPurchaseParams(productId = ProductId(plan.productId)),
                    preferredPurchaseType = PreferredPurchaseType.ONE_STEP,
                    sdkTheme = SdkTheme.LIGHT,
                    purchaseEventListener = null,
                )
                .await()
            confirmIfNeeded(result)
            acknowledge(result.purchaseId.value)
            applyOwnedPurchases(queryOwnedPurchases(), restored = false)
            _events.emit(BillingEvent.Purchased)
        } catch (cancelled: RuStorePaymentException.ProductPurchaseCancelled) {
            _events.emit(BillingEvent.Canceled)
        } catch (_: Exception) {
            _events.emit(BillingEvent.Error("rustore_unavailable"))
        }
    }

    override suspend fun restorePurchases() {
        if (!configured) {
            _events.emit(BillingEvent.Error("rustore_unconfigured"))
            return
        }
        try {
            applyOwnedPurchases(queryOwnedPurchases(), restored = true)
        } catch (_: Exception) {
            _events.emit(BillingEvent.Error("rustore_unavailable"))
        }
    }

    override suspend fun activateOfflineLicense(rawKey: String): Boolean =
        licenseActivator.activate(rawKey)

    override fun handleStoreIntent(intent: Any?, firstCreate: Boolean) {
        if (!configured) return
        val androidIntent = intent as? android.content.Intent ?: return
        runCatching {
            RuStorePayClient.instance.getIntentInteractor()
                .proceedIntent(androidIntent, sdkTheme = SdkTheme.LIGHT)
        }
    }

    private suspend fun confirmIfNeeded(result: ProductPurchaseResult) {
        if (result.purchaseType == PurchaseType.TWO_STEP) {
            RuStorePayClient.instance.getPurchaseInteractor()
                .confirmTwoStepPurchase(result.purchaseId, null)
                .await()
        }
    }

    private suspend fun acknowledge(purchaseId: String) {
        runCatching {
            RuStorePayClient.instance.getPurchaseInteractor()
                .updateAcknowledgementState(
                    purchaseId = ru.rustore.sdk.pay.model.PurchaseId(purchaseId),
                    state = AcknowledgementState.ACKNOWLEDGED,
                    developerPayload = null,
                )
                .await()
        }
    }

    private suspend fun queryOwnedPurchases(): List<Purchase> =
        RuStorePayClient.instance.getPurchaseInteractor().getPurchases().await()

    private suspend fun applyOwnedPurchases(purchases: List<Purchase>, restored: Boolean) {
        val owned = purchases.mapNotNull { it.toOwnedPremium() }
        val verified = owned.mapNotNull { purchase ->
            val result = purchaseVerifier.verifyPurchase(
                VerifiedPurchaseInput(
                    productIds = listOf(purchase.productId),
                    purchaseToken = purchase.purchaseToken,
                    purchaseTimeEpochMs = purchase.purchaseTimeEpochMs,
                    purchased = true,
                    acknowledged = purchase.acknowledged,
                ),
            )
            (result as? PurchaseVerificationResult.Verified)?.let { it to purchase }
        }
        val best = verified.maxByOrNull { planRank(it.first.plan) }
        val current = store.current()
        if (best != null) {
            val (verification, purchase) = best
            store.saveVerified(
                EntitlementState(
                    isPremium = true,
                    activePlan = verification.plan,
                    source = EntitlementSource.RUSTORE,
                    expiresAtEpochMillis = purchase.expiresAtEpochMs
                        ?: StorePurchaseExpiry.resolveExpiresAt(
                            plan = verification.plan,
                            purchaseToken = verification.purchaseToken,
                            purchaseTimeEpochMs = purchase.purchaseTimeEpochMs,
                            current = current,
                            nowEpochMs = clock(),
                        ),
                    lastVerifiedAtEpochMillis = clock(),
                    freePdfXlsxExportsUsed = current.freePdfXlsxExportsUsed,
                    freeReceiptsUsed = current.freeReceiptsUsed,
                    offlineLicensePayload = current.offlineLicensePayload,
                    purchaseToken = verification.purchaseToken,
                ),
            )
            if (restored) _events.emit(BillingEvent.Restored)
            return
        }
        if (restored && current.source == EntitlementSource.RUSTORE) {
            store.clearPremiumKeepingCounters()
        }
        if (restored) _events.emit(BillingEvent.Restored)
    }

    private fun planRank(plan: SubscriptionPlan): Int = when (plan) {
        SubscriptionPlan.LIFETIME -> 3
        SubscriptionPlan.YEARLY -> 2
        SubscriptionPlan.MONTHLY -> 1
    }
}

private data class RuStoreOwnedPurchase(
    val productId: String,
    val purchaseToken: String,
    val purchaseTimeEpochMs: Long,
    val expiresAtEpochMs: Long?,
    val acknowledged: Boolean,
)

private fun Purchase.toOwnedPremium(): RuStoreOwnedPurchase? = when (this) {
    is ProductPurchase -> {
        val active = status == ProductPurchaseStatus.CONFIRMED || status == ProductPurchaseStatus.PAID
        if (!active) null else RuStoreOwnedPurchase(
            productId = productId.value,
            purchaseToken = purchaseId.value,
            purchaseTimeEpochMs = purchaseTime?.time ?: 0L,
            expiresAtEpochMs = null,
            acknowledged = acknowledgementState == AcknowledgementState.ACKNOWLEDGED,
        )
    }
    is SubscriptionPurchase -> {
        val active = status == SubscriptionPurchaseStatus.ACTIVE ||
            status == SubscriptionPurchaseStatus.PAUSED
        if (!active) null else RuStoreOwnedPurchase(
            productId = productId.value,
            purchaseToken = purchaseId.value,
            purchaseTimeEpochMs = purchaseTime?.time ?: 0L,
            expiresAtEpochMs = expirationDate.time,
            acknowledged = acknowledgementState == AcknowledgementState.ACKNOWLEDGED,
        )
    }
    else -> null
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { value ->
        if (continuation.isActive) continuation.resume(value)
    }
    addOnFailureListener { error ->
        if (continuation.isActive) continuation.resumeWithException(error)
    }
}
