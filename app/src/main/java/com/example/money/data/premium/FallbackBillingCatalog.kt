package com.example.money.data.premium

import com.example.money.domain.premium.SubscriptionPlan

object FallbackBillingCatalog {
    fun products(): List<BillingProduct> = listOf(
        BillingProduct(SubscriptionPlan.LIFETIME, "Навсегда", "249 TJS / $22.99"),
        BillingProduct(SubscriptionPlan.YEARLY, "Год", "129 TJS / $11.99"),
        BillingProduct(SubscriptionPlan.MONTHLY, "Месяц", "19 TJS / $1.79"),
    )
}
