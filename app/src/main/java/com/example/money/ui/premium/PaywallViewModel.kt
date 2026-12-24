package com.example.money.ui.premium

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.data.premium.BillingEvent
import com.example.money.data.premium.BillingGateway
import com.example.money.data.premium.BillingProduct
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PaywallViewModel(
    private val billingGateway: BillingGateway,
) : ViewModel() {
    val products: StateFlow<List<BillingProduct>> = billingGateway.products.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val entitlement: StateFlow<EntitlementState> = billingGateway.entitlementState.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        EntitlementState(),
    )
    val events = billingGateway.events

    init {
        viewModelScope.launch { billingGateway.loadProducts() }
    }

    fun purchase(plan: SubscriptionPlan, activity: Any?) {
        viewModelScope.launch { billingGateway.launchPurchase(plan, activity) }
    }

    fun restore() {
        viewModelScope.launch { billingGateway.restorePurchases() }
    }

    class Factory(
        private val billingGateway: BillingGateway,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PaywallViewModel(billingGateway) as T
    }
}

fun BillingEvent.isTerminalSuccess(): Boolean =
    this is BillingEvent.Purchased || this is BillingEvent.Restored
