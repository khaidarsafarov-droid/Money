package com.example.money.ui.util

import com.example.money.domain.util.Formatters
import com.example.money.domain.util.MoneyFormatters
import com.example.money.settings.CurrencyRegion
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class FormattersTest {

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
    fun currencyFromCents_usesThePassedCurrencyCode() {
        Formatters.activeRegion = CurrencyRegion.US
        val usd = Formatters.currencyFromCents(1_234L, "USD")
        val tjs = Formatters.currencyFromCents(1_234L, "TJS")
        assertNotEquals(usd, tjs)
        assertEquals(usd, Formatters.currencyFromCents(1_234L, "US"))
        assertEquals(MoneyFormatters.fromCents(1_234L, "USD"), usd)
    }

    @Test
    fun currencyFromCents_withoutCode_usesTheSettingsRegion() {
        Formatters.activeRegion = CurrencyRegion.fromCode("EUR")
        assertEquals(
            Formatters.currencyFromCents(100L, "EUR"),
            Formatters.currencyFromCents(100L),
        )
        Formatters.activeRegion = CurrencyRegion.US
    }

    @Test
    fun currencyFromCents_hidesZeroCentsAndKeepsNbsp() {
        val whole = Formatters.currencyFromCents(5_472_900L, "USD")
        val fractional = Formatters.currencyFromCents(356_179L, "USD")
        assertEquals("54\u00A0729\u00A0$", whole)
        assertEquals("3\u00A0561,79\u00A0$", fractional)
        assertFalse(whole.contains(' '))
    }
}
