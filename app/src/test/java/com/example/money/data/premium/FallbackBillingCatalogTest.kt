package com.example.money.data.premium

import com.example.money.domain.premium.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class FallbackBillingCatalogTest {

    @Test
    fun tajikLocaleUsesCheaperSomoniPrices() {
        val products = FallbackBillingCatalog.products(Locale.forLanguageTag("tg-TJ"))
        assertEquals("9 TJS", products.price(SubscriptionPlan.MONTHLY))
        assertEquals("59 TJS", products.price(SubscriptionPlan.YEARLY))
        assertEquals("119 TJS", products.price(SubscriptionPlan.LIFETIME))
    }

    @Test
    fun uzbekLocaleUsesCheaperSomPrices() {
        val products = FallbackBillingCatalog.products(Locale.forLanguageTag("uz-UZ"))
        assertEquals("9 900 UZS", products.price(SubscriptionPlan.MONTHLY))
        assertEquals("69 000 UZS", products.price(SubscriptionPlan.YEARLY))
        assertEquals("129 000 UZS", products.price(SubscriptionPlan.LIFETIME))
    }

    @Test
    fun kazakhLocaleUsesCheaperTengePrices() {
        val products = FallbackBillingCatalog.products(Locale.forLanguageTag("kk-KZ"))
        assertEquals("390 ₸", products.price(SubscriptionPlan.MONTHLY))
        assertEquals("2 490 ₸", products.price(SubscriptionPlan.YEARLY))
        assertEquals("4 990 ₸", products.price(SubscriptionPlan.LIFETIME))
    }

    @Test
    fun usLocaleKeepsUsdCatalog() {
        val products = FallbackBillingCatalog.products(Locale.US)
        assertEquals("$1.79", products.price(SubscriptionPlan.MONTHLY))
        assertEquals("$11.99", products.price(SubscriptionPlan.YEARLY))
        assertEquals("$22.99", products.price(SubscriptionPlan.LIFETIME))
    }

    private fun List<BillingProduct>.price(plan: SubscriptionPlan): String =
        first { it.plan == plan }.formattedPrice
}
