package com.example.money.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class AdNetworkRouterTest {

    @Test
    fun russiaAndBelarusPreferYandexWithAdMobFallbackOnPlay() {
        val ruSim = AdNetworkRouter.resolveOrder(
            billingStore = "play",
            simCountryIso = "ru",
            networkCountryIso = null,
        )
        assertEquals(AdNetwork.YANDEX, ruSim.primary)
        assertEquals(AdNetwork.ADMOB, ruSim.fallback)

        val byNet = AdNetworkRouter.resolveOrder(
            billingStore = "play",
            simCountryIso = "tj",
            networkCountryIso = "BY",
        )
        assertEquals(AdNetwork.YANDEX, byNet.primary)
        assertEquals(AdNetwork.ADMOB, byNet.fallback)
    }

    @Test
    fun tajikistanAndUsPreferAdMobWithYandexFallbackEvenWithRussianLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ru-RU"))

            val tj = AdNetworkRouter.resolveOrder(
                billingStore = "play",
                simCountryIso = "tj",
                networkCountryIso = "tj",
            )
            assertEquals(AdNetwork.ADMOB, tj.primary)
            assertEquals(AdNetwork.YANDEX, tj.fallback)

            val us = AdNetworkRouter.resolveOrder(
                billingStore = "play",
                simCountryIso = "US",
                networkCountryIso = "US",
            )
            assertEquals(AdNetwork.ADMOB, us.primary)
            assertEquals(AdNetwork.YANDEX, us.fallback)

            val unknown = AdNetworkRouter.resolveOrder(
                billingStore = "play",
                simCountryIso = null,
                networkCountryIso = "",
            )
            assertEquals(AdNetwork.ADMOB, unknown.primary)
            assertEquals(AdNetwork.YANDEX, unknown.fallback)
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun rustoreFlavorAlwaysUsesYandexWithoutAdMobFallback() {
        val order = AdNetworkRouter.resolveOrder(
            billingStore = "rustore",
            simCountryIso = "TJ",
            networkCountryIso = "US",
        )
        assertEquals(AdNetwork.YANDEX, order.primary)
        assertNull(order.fallback)
    }
}
