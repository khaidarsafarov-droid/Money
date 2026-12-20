package com.example.money.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class CurrencyRegionLocaleTest {

    @Test
    fun russianLocaleUsesRubles() {
        assertEquals("RUB", CurrencyRegion.fromLocale(Locale.forLanguageTag("ru-RU")).currencyCode)
    }

    @Test
    fun usLocaleUsesDollars() {
        assertEquals("USD", CurrencyRegion.fromLocale(Locale.US).currencyCode)
    }

    @Test
    fun unknownLocaleFallsBackToUsd() {
        assertEquals("USD", CurrencyRegion.fromLocale(Locale.ROOT).currencyCode)
    }
}
