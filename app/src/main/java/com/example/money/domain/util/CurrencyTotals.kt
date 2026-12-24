package com.example.money.domain.util

import java.util.Currency

object CurrencyTotals {
    fun format(totals: Map<String, Long>): String =
        totals.entries
            .filter { it.value != 0L }
            .sortedBy { it.key }
            .joinToString(" · ") { (code, minor) -> formatMinor(minor, code) }

    fun formatMinor(storedHundredths: Long, currencyCode: String): String {
        val code = currencyCode.trim().uppercase().ifBlank { "USD" }
        return MoneyFormatters.fromCents(storedHundredths, code)
    }

    fun fractionDigits(currencyCode: String): Int =
        try {
            Currency.getInstance(currencyCode.trim().uppercase()).defaultFractionDigits.coerceAtLeast(0)
        } catch (_: IllegalArgumentException) {
            2
        }
}
