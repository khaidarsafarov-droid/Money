package com.example.money.data.premium

import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

data class BillingProduct(
    val plan: SubscriptionPlan,
    val title: String,
    val formattedPrice: String,
    val offerToken: String? = null,
)

sealed class BillingEvent {
    data object Idle : BillingEvent()
    data object Loading : BillingEvent()
    data object Purchased : BillingEvent()
    data object Pending : BillingEvent()
    data object Canceled : BillingEvent()
    data class Error(val message: String) : BillingEvent()
    data object Restored : BillingEvent()
}

interface BillingGateway {
    val entitlementState: Flow<EntitlementState>
    val events: SharedFlow<BillingEvent>
    val products: Flow<List<BillingProduct>>

    suspend fun loadProducts()
    suspend fun launchPurchase(plan: SubscriptionPlan, activity: Any?)
    suspend fun restorePurchases()
    suspend fun activateOfflineLicense(rawKey: String): Boolean
    fun handleStoreIntent(intent: Any?, firstCreate: Boolean = false) = Unit
}
