package com.example.money.data.premium

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineLicenseVisibilityPolicyTest {

    private fun show(
        configured: Boolean = true,
        store: String = "play",
        billingAvailable: Boolean = true,
        countries: Collection<String> = listOf("US"),
    ) = OfflineLicenseVisibilityPolicy.shouldShowActivationKey(
        isKeyConfigured = configured,
        billingStore = store,
        isStoreBillingAvailable = billingAvailable,
        countryCodes = countries,
    )

    @Test
    fun hiddenWhenKeyNotConfiguredEvenInRestrictedCountries() {
        assertFalse(show(configured = false, countries = listOf("RU")))
        assertFalse(show(configured = false, countries = listOf("BY")))
        assertFalse(show(configured = false, countries = listOf("ru", "by")))
    }

    @Test
    fun hiddenWhenKeyNotConfiguredOnRuStoreOrWithoutPlayBilling() {
        assertFalse(show(configured = false, store = "rustore", countries = listOf("RU")))
        assertFalse(show(configured = false, billingAvailable = false))
    }

    @Test
    fun hiddenInSupportedCountriesWhenPlayBillingAvailable() {
        for (country in listOf("US", "TJ", "KZ", "DE")) {
            assertFalse("expected hidden in $country", show(countries = listOf(country)))
            assertFalse("expected hidden in $country", show(countries = listOf(country.lowercase(), "", country)))
        }
    }

    @Test
    fun hiddenWhenNoCountryDetectedAndPlayBillingAvailable() {
        assertFalse(show(countries = emptyList()))
        assertFalse(show(countries = listOf("", "  ")))
    }

    @Test
    fun shownInRussiaAndBelarusCaseInsensitive() {
        assertTrue(show(countries = listOf("RU")))
        assertTrue(show(countries = listOf("BY")))
        assertTrue(show(countries = listOf("ru")))
        assertTrue(show(countries = listOf("by")))
        assertTrue(show(countries = listOf(" Ru ")))
        assertTrue(show(countries = listOf("By")))
    }

    @Test
    fun shownWhenAnyDetectedCountryIsRestricted() {
        assertTrue(show(countries = listOf("us", "RU", "de")))
        assertTrue(show(countries = listOf("KZ", "by")))
    }

    @Test
    fun shownWhenStoreBillingUnavailableEvenInSupportedCountries() {
        for (country in listOf("US", "TJ", "KZ", "DE")) {
            assertTrue(
                "expected shown in $country without Play Billing",
                show(billingAvailable = false, countries = listOf(country)),
            )
        }
        assertTrue(show(billingAvailable = false, countries = emptyList()))
    }

    @Test
    fun shownForRuStoreFlavor() {
        assertTrue(show(store = "rustore"))
        assertTrue(show(store = "RuStore", countries = listOf("US")))
    }

    @Test
    fun restrictedCountriesAreRussiaAndBelarus() {
        assertTrue(OfflineLicenseVisibilityPolicy.RESTRICTED_BILLING_COUNTRIES == setOf("RU", "BY"))
    }

    @Test
    fun ruRuLocaleInTajikistanOrWithoutSimDoesNotShowActivationKey() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.Builder().setLanguage("ru").setRegion("RU").build())
            val tjCodes = OfflineLicenseVisibilityPolicy.collectTelephonyCountryCodes(
                simCountryIso = "tj",
                networkCountryIso = "tj",
            )
            assertEquals(listOf("TJ"), tjCodes)
            assertFalse(show(countries = tjCodes))

            val emptyCodes = OfflineLicenseVisibilityPolicy.collectTelephonyCountryCodes(
                simCountryIso = "",
                networkCountryIso = null,
            )
            assertEquals(emptyList<String>(), emptyCodes)
            assertFalse(show(countries = emptyCodes))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
