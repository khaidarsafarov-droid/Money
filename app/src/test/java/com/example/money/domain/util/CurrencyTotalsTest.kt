package com.example.money.domain.util

import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CurrencyTotalsTest {

    private lateinit var previousLocale: Locale

    @Before
    fun pinRussianLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun splitTotals_keepEachCurrency() {
        val text = CurrencyTotals.format(
            mapOf(
                "USD" to 12_000L,
                "EUR" to 4_500L,
            ),
        )
        assertTrue(text.contains(MoneyFormatters.fromCents(12_000L, "USD")))
        assertTrue(text.contains(MoneyFormatters.fromCents(4_500L, "EUR")))
        assertTrue(text.contains(" · "))
        assertFalse(text.contains(",00"))
        assertFalse(text.contains(".00"))
    }

    @Test
    fun zeroDecimalCurrency_doesNotInventCents() {
        assertEquals(0, CurrencyTotals.fractionDigits("JPY"))
        val formatted = CurrencyTotals.formatMinor(120_000L, "JPY")
        assertTrue(!formatted.contains("."))
        assertTrue(!formatted.contains(","))
        assertTrue(formatted.contains("1\u00A0200") || formatted.contains("1200"))
    }
}
