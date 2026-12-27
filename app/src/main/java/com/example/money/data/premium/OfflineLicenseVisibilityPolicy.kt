package com.example.money.data.premium

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale

/**
 * Decides whether the offline activation key card is shown in Premium settings.
 *
 * The card is shown only when a verification public key is embedded in the build
 * and Google Play billing is not the working purchase path: a non-Play store
 * flavor (for example RuStore), a device where Play Billing is unavailable, or a
 * user in a country where Google Play billing does not work (RU, BY).
 */
object OfflineLicenseVisibilityPolicy {
    val RESTRICTED_BILLING_COUNTRIES: Set<String> = setOf("RU", "BY")

    private const val PLAY_STORE = "play"

    fun shouldShowActivationKey(
        isKeyConfigured: Boolean,
        billingStore: String,
        isStoreBillingAvailable: Boolean,
        countryCodes: Collection<String>,
    ): Boolean {
        if (!isKeyConfigured) return false
        if (!billingStore.trim().equals(PLAY_STORE, ignoreCase = true)) return true
        if (!isStoreBillingAvailable) return true
        return countryCodes.any { normalize(it) in RESTRICTED_BILLING_COUNTRIES }
    }

    /**
     * SIM country, network country and the default locale country, in that order.
     * Blank values are dropped. Reading telephony never requires a runtime
     * permission for these fields, but any failure is swallowed safely.
     */
    fun detectDeviceCountryCodes(context: Context): List<String> {
        val codes = mutableListOf<String>()
        runCatching {
            val telephony = context.applicationContext
                .getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            telephony?.simCountryIso?.let(codes::add)
            telephony?.networkCountryIso?.let(codes::add)
        }
        runCatching { Locale.getDefault().country?.let(codes::add) }
        return codes.map(::normalize).filter { it.isNotEmpty() }.distinct()
    }

    private fun normalize(code: String?): String =
        code?.trim()?.uppercase(Locale.ROOT).orEmpty()
}
