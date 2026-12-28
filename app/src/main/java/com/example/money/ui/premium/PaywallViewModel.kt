package com.example.money.ui.premium

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.data.premium.BillingEvent
import com.example.money.data.premium.BillingGateway
import com.example.money.data.premium.BillingProduct
import com.example.money.domain.premium.SubscriptionPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PaywallViewModel(
    private val gateway: BillingGateway,
) : ViewModel() {

    val products: StateFlow<List<BillingProduct>> = gateway.products.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val events = gateway.events

    private val _isLoadingProducts = MutableStateFlow(true)
    val isLoadingProducts: StateFlow<Boolean> = _isLoadingProducts.asStateFlow()

    init {
        retryLoadProducts()
    }

    fun retryLoadProducts() {
        viewModelScope.launch {
            _isLoadingProducts.value = true
            try {
                gateway.loadProducts()
            } finally {
                _isLoadingProducts.value = false
            }
        }
    }

    fun buy(plan: SubscriptionPlan, activity: Activity?) {
        viewModelScope.launch { gateway.launchPurchase(plan, activity) }
    }

    fun buyRemoveAds(activity: Activity?) {
        buy(SubscriptionPlan.LIFETIME, activity)
    }

    fun restore() {
        viewModelScope.launch { gateway.restorePurchases() }
    }

    class Factory(private val gateway: BillingGateway) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PaywallViewModel(gateway) as T
    }
}

fun BillingEvent.isTerminalSuccess(): Boolean =
    this is BillingEvent.Purchased || this is BillingEvent.Restored
