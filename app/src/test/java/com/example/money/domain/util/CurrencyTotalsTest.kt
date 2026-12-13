package com.example.money.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyTotalsTest {

    @Test
    fun splitTotals_keepEachCurrency() {
        val text = CurrencyTotals.format(
            mapOf(
                "USD" to 12_000L,
                "EUR" to 4_500L,
            ),
        )
        assertTrue(text.contains("120.00"))
        assertTrue(text.contains("45.00"))
        assertTrue(text.contains(" · "))
    }

    @Test
    fun zeroDecimalCurrency_doesNotInventCents() {
        assertEquals(0, CurrencyTotals.fractionDigits("JPY"))
        val formatted = CurrencyTotals.formatMinor(120_000L, "JPY")
        assertTrue(!formatted.contains("."))
        assertTrue(formatted.contains("1200"))
    }
}
