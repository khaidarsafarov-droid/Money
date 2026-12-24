package com.example.money.data.premium

import android.content.Context
import kotlinx.coroutines.CoroutineScope

object BillingGatewayFactory {
    fun create(
        context: Context,
        store: EntitlementStore,
        scope: CoroutineScope,
    ): BillingGateway = GooglePlayBillingManager(context, store, scope)
}
