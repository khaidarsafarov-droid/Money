package com.example.money.data.premium

import com.example.money.domain.premium.SubscriptionPlan
import java.util.Currency
import java.util.Locale

/**
 * Offline paywall prices. Google Play still charges the country price configured
 * in Play Console; this catalog is only shown when store products cannot load.
 *
 * CIS amounts follow local purchasing power instead of a straight USD conversion,
 * which is too expensive for Tajikistan, Uzbekistan, Kyrgyzstan, Kazakhstan, and
 * neighboring markets.
 */
object FallbackBillingCatalog {
    fun products(locale: Locale = Locale.getDefault()): List<BillingProduct> {
        val prices = pricesFor(locale)
        return listOf(
            BillingProduct(SubscriptionPlan.LIFETIME, "Навсегда", prices.lifetime),
            BillingProduct(SubscriptionPlan.YEARLY, "Год", prices.yearly),
            BillingProduct(SubscriptionPlan.MONTHLY, "Месяц", prices.monthly),
        )
    }

    internal fun pricesFor(locale: Locale): FallbackPlanPrices {
        val country = locale.country.uppercase(Locale.ROOT)
        val currency = runCatching { Currency.getInstance(locale).currencyCode }.getOrNull().orEmpty()
        return when {
            country == "TJ" || currency == "TJS" ->
                FallbackPlanPrices(monthly = "9 TJS", yearly = "59 TJS", lifetime = "119 TJS")
            country == "UZ" || currency == "UZS" ->
                FallbackPlanPrices(monthly = "9 900 UZS", yearly = "69 000 UZS", lifetime = "129 000 UZS")
            country == "KG" || currency == "KGS" ->
                FallbackPlanPrices(monthly = "69 KGS", yearly = "449 KGS", lifetime = "890 KGS")
            country == "KZ" || currency == "KZT" ->
                FallbackPlanPrices(monthly = "390 ₸", yearly = "2 490 ₸", lifetime = "4 990 ₸")
            country == "RU" || currency == "RUB" ->
                FallbackPlanPrices(monthly = "79 ₽", yearly = "490 ₽", lifetime = "990 ₽")
            country == "AM" || currency == "AMD" ->
                FallbackPlanPrices(monthly = "390 AMD", yearly = "2 490 AMD", lifetime = "4 990 AMD")
            country == "AZ" || currency == "AZN" ->
                FallbackPlanPrices(monthly = "1,49 AZN", yearly = "9,90 AZN", lifetime = "19,90 AZN")
            country == "BY" || currency == "BYN" ->
                FallbackPlanPrices(monthly = "2,49 BYN", yearly = "14,90 BYN", lifetime = "29,90 BYN")
            country == "MD" || currency == "MDL" ->
                FallbackPlanPrices(monthly = "19 MDL", yearly = "119 MDL", lifetime = "229 MDL")
            else ->
                FallbackPlanPrices(monthly = "$1.79", yearly = "$11.99", lifetime = "$22.99")
        }
    }
}

internal data class FallbackPlanPrices(
    val monthly: String,
    val yearly: String,
    val lifetime: String,
)
