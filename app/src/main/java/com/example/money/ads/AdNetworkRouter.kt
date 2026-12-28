package com.example.money.ads

import android.content.Context
import android.telephony.TelephonyManager
import com.example.money.BuildConfig
import java.util.Locale

/**
 * Pure, region-aware ad network router.
 *
 * Uses TelephonyManager SIM & network country ISO codes + BuildConfig.BILLING_STORE
 * (NEVER Locale.getDefault().country, so Russian-speaking users in TJ/US/EU/CIS still
 * receive AdMob primary with Yandex fallback).
 */
object AdNetworkRouter {

    private val yandexFirstCountries = setOf("RU", "BY")

    fun resolveOrder(
        billingStore: String,
        simCountryIso: String?,
        networkCountryIso: String?,
    ): AdNetworkOrder {
        if (billingStore.equals("rustore", ignoreCase = true)) {
            return AdNetworkOrder(primary = AdNetwork.YANDEX, fallback = null)
        }
        val countries = listOfNotNull(
            normalizeCountry(simCountryIso),
            normalizeCountry(networkCountryIso),
        )
        if (countries.any { it in yandexFirstCountries }) {
            return AdNetworkOrder(primary = AdNetwork.YANDEX, fallback = AdNetwork.ADMOB)
        }
        return AdNetworkOrder(primary = AdNetwork.ADMOB, fallback = AdNetwork.YANDEX)
    }

    fun detectOrder(
        context: Context,
        billingStore: String = BuildConfig.BILLING_STORE,
    ): AdNetworkOrder {
        val tm = runCatching {
            context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        }.getOrNull()
        val sim = runCatching { tm?.simCountryIso }.getOrNull()
        val network = runCatching { tm?.networkCountryIso }.getOrNull()
        return resolveOrder(
            billingStore = billingStore,
            simCountryIso = sim,
            networkCountryIso = network,
        )
    }

    private fun normalizeCountry(raw: String?): String? {
        val trimmed = raw?.trim()?.uppercase(Locale.ROOT) ?: return null
        return trimmed.takeIf { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
    }
}
