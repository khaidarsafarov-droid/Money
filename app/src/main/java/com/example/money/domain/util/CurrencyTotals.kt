package com.example.money.domain.util

import java.util.Currency
import kotlin.math.abs
import kotlin.math.pow

object CurrencyTotals {
    fun format(totals: Map<String, Long>): String =
        totals.entries
            .filter { it.value != 0L }
            .sortedBy { it.key }
            .joinToString(" · ") { (code, minor) -> formatMinor(minor, code) }

    fun formatMinor(storedHundredths: Long, currencyCode: String): String {
        val code = currencyCode.trim().uppercase().ifBlank { "USD" }
        val digits = fractionDigits(code)
        val negative = storedHundredths < 0
        val absolute = abs(storedHundredths)
        val displayFactor = 10.0.pow(digits).toLong().coerceAtLeast(1L)
        val displayMinor = absolute * displayFactor / 100L
        val major = displayMinor / displayFactor
        val fraction = displayMinor % displayFactor
        val number = if (digits == 0) {
            major.toString()
        } else {
            major.toString() + "." + fraction.toString().padStart(digits, '0')
        }
        return (if (negative) "-" else "") + symbol(code) + number
    }

    fun fractionDigits(currencyCode: String): Int =
        try {
            Currency.getInstance(currencyCode.trim().uppercase()).defaultFractionDigits.coerceAtLeast(0)
        } catch (_: IllegalArgumentException) {
            2
        }

    private fun symbol(code: String): String =
        try {
            Currency.getInstance(code).symbol
        } catch (_: IllegalArgumentException) {
            code
        }
}
