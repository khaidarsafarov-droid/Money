package com.example.money.domain.premium

data class OfflineFxRates(
    val usdToTjs: Double = 10.80,
    val rubToTjs: Double = 0.12,
    val baseCurrency: String = "TJS",
)

object OfflineFx {
    fun toTjs(amountCents: Long, currency: String, rates: OfflineFxRates): Long {
        val major = amountCents / 100.0
        val tjs = when (currency.uppercase()) {
            "TJS" -> major
            "USD" -> major * rates.usdToTjs
            "RUB" -> major * rates.rubToTjs
            else -> major
        }
        return Math.round(tjs * 100.0)
    }

    fun convert(
        amountCents: Long,
        fromCurrency: String,
        toCurrency: String,
        rates: OfflineFxRates,
    ): Long {
        if (fromCurrency.equals(toCurrency, ignoreCase = true)) return amountCents
        val tjs = toTjs(amountCents, fromCurrency, rates)
        if (toCurrency.equals("TJS", ignoreCase = true)) return tjs
        val tjsMajor = tjs / 100.0
        val converted = when (toCurrency.uppercase()) {
            "USD" -> if (rates.usdToTjs == 0.0) tjsMajor else tjsMajor / rates.usdToTjs
            "RUB" -> if (rates.rubToTjs == 0.0) tjsMajor else tjsMajor / rates.rubToTjs
            else -> tjsMajor
        }
        return Math.round(converted * 100.0)
    }
}
