package com.example.money.domain.util

import com.example.money.settings.CurrencyRegion
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MoneyFormattersTest {

    private lateinit var previousLocale: Locale

    @Before
    fun pinRussianLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
        Formatters.activeRegion = CurrencyRegion.US
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
        Formatters.activeRegion = CurrencyRegion.US
    }

    @Test
    fun wholeAmountsHideZeroFraction() {
        assertEquals("54\u00A0729\u00A0$", MoneyFormatters.fromCents(5_472_900L, "USD"))
        assertEquals("920\u00A0$", MoneyFormatters.fromCents(92_000L, "USD"))
        assertEquals("1\u00A0000\u00A0$", MoneyFormatters.fromCents(100_000L, "USD"))
        assertFalse(MoneyFormatters.fromCents(5_472_900L, "USD").contains(",00"))
        assertFalse(MoneyFormatters.fromCents(92_000L, "USD").contains(",00"))
    }

    @Test
    fun nonZeroCentsStayVisible() {
        assertEquals("3\u00A0561,79\u00A0$", MoneyFormatters.fromCents(356_179L, "USD"))
        assertTrue(MoneyFormatters.fromCents(356_179L, "USD").contains(",79"))
    }

    @Test
    fun usesNbspForGroupingAndCurrencyGap() {
        val formatted = MoneyFormatters.fromCents(5_472_900L, "USD")
        assertTrue(formatted.contains('\u00A0'))
        assertFalse(formatted.contains(' '))
        assertFalse(formatted.contains('\u202F'))
        val gapBeforeSymbol = formatted[formatted.lastIndex - 1]
        assertEquals('\u00A0', gapBeforeSymbol)
    }

    @Test
    fun respectsRecordCurrency() {
        val usd = MoneyFormatters.fromCents(12_000L, "USD")
        val tjs = MoneyFormatters.fromCents(12_000L, "TJS")
        val eur = MoneyFormatters.fromCents(12_000L, "EUR")
        assertNotEquals(usd, tjs)
        assertNotEquals(usd, eur)
        assertTrue(usd.endsWith("$") || usd.contains("$"))
        assertTrue(eur.contains("€") || eur.contains("EUR"))
        assertEquals(usd, Formatters.currencyFromCents(12_000L, "USD"))
        assertEquals(usd, Formatters.currencyFromCents(12_000L, "US"))
    }

    @Test
    fun hideMasksTheAmount() {
        assertEquals(MoneyFormatters.MASKED_AMOUNT, MoneyFormatters.fromCents(12_000L, "USD", hide = true))
        assertEquals(Formatters.MASKED_AMOUNT, Formatters.currencyFromCents(12_000L, hide = true))
    }

    @Test
    fun formattersDelegatesToMoneyFormatters() {
        assertEquals(
            MoneyFormatters.fromCents(356_179L, "EUR"),
            Formatters.currencyFromCents(356_179L, "EUR"),
        )
        assertEquals(
            MoneyFormatters.currency(920.0, CurrencyRegion.US),
            Formatters.currencyCompact(920.0, CurrencyRegion.US),
        )
    }
}
