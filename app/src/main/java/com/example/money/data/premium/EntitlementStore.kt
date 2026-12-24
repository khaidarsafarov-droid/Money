package com.example.money.data.premium

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.SubscriptionPlan
import com.example.money.domain.premium.isEffectivelyPremium
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.entitlementStateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = EntitlementStore.DATASTORE_NAME,
)

class EntitlementStore(
    context: Context,
    private val mac: EntitlementMac = FallbackEntitlementMac(context),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val dataStore = context.applicationContext.entitlementStateDataStore

    val state: Flow<EntitlementState> = dataStore.data.map { prefs -> readState(prefs) }

    suspend fun current(): EntitlementState = state.first()

    suspend fun saveVerified(state: EntitlementState) {
        persist(state.copy(integrityOk = true, lastVerifiedAtEpochMillis = clock()))
    }

    suspend fun save(state: EntitlementState) {
        persist(state.copy(integrityOk = true))
    }

    suspend fun incrementPdfXlsxExports(): EntitlementState {
        val current = current()
        val updated = current.copy(freePdfXlsxExportsUsed = current.freePdfXlsxExportsUsed + 1)
        persist(updated)
        return updated
    }

    suspend fun incrementReceipts(): EntitlementState {
        val current = current()
        val updated = current.copy(freeReceiptsUsed = current.freeReceiptsUsed + 1)
        persist(updated)
        return updated
    }

    suspend fun overwriteHmacForTests(hmac: String) {
        dataStore.edit { prefs ->
            prefs[KEY_HMAC] = hmac
        }
    }

    suspend fun clearPremiumKeepingCounters() {
        val current = current()
        persist(
            EntitlementState(
                freePdfXlsxExportsUsed = current.freePdfXlsxExportsUsed,
                freeReceiptsUsed = current.freeReceiptsUsed,
            ),
        )
    }

    fun effectivePremium(state: EntitlementState): Boolean =
        state.isEffectivelyPremium(clock())

    private suspend fun persist(state: EntitlementState) {
        val payload = canonicalPayload(state)
        val signature = Base64.getEncoder().encodeToString(mac.sign(payload.toByteArray()))
        dataStore.edit { prefs ->
            prefs[KEY_PREMIUM] = state.isPremium
            prefs[KEY_PLAN] = state.activePlan?.name.orEmpty()
            prefs[KEY_SOURCE] = state.source.name
            prefs[KEY_EXPIRES] = state.expiresAtEpochMillis ?: 0L
            prefs[KEY_VERIFIED] = state.lastVerifiedAtEpochMillis
            prefs[KEY_PDF] = state.freePdfXlsxExportsUsed
            prefs[KEY_RECEIPTS] = state.freeReceiptsUsed
            prefs[KEY_LICENSE] = state.offlineLicensePayload
            prefs[KEY_PURCHASE_TOKEN] = state.purchaseToken
            prefs[KEY_HMAC] = signature
        }
    }

    private fun readState(prefs: Preferences): EntitlementState {
        val raw = EntitlementState(
            isPremium = prefs[KEY_PREMIUM] ?: false,
            activePlan = prefs[KEY_PLAN]?.let { name ->
                SubscriptionPlan.entries.firstOrNull { it.name == name }
            },
            source = prefs[KEY_SOURCE]?.let { name ->
                EntitlementSource.entries.firstOrNull { it.name == name }
            } ?: EntitlementSource.NONE,
            expiresAtEpochMillis = prefs[KEY_EXPIRES]?.takeIf { it > 0L },
            lastVerifiedAtEpochMillis = prefs[KEY_VERIFIED] ?: 0L,
            freePdfXlsxExportsUsed = prefs[KEY_PDF] ?: 0,
            freeReceiptsUsed = prefs[KEY_RECEIPTS] ?: 0,
            offlineLicensePayload = prefs[KEY_LICENSE].orEmpty(),
            purchaseToken = prefs[KEY_PURCHASE_TOKEN].orEmpty(),
        )
        val storedMac = prefs[KEY_HMAC]
        if (storedMac.isNullOrBlank()) {
            return if (!raw.isPremium && raw.source == EntitlementSource.NONE) {
                raw.copy(integrityOk = true)
            } else {
                EntitlementState(
                    freePdfXlsxExportsUsed = raw.freePdfXlsxExportsUsed,
                    freeReceiptsUsed = raw.freeReceiptsUsed,
                    integrityOk = false,
                )
            }
        }
        val expected = runCatching { Base64.getDecoder().decode(storedMac) }.getOrNull()
        val ok = expected != null && mac.verify(canonicalPayload(raw).toByteArray(), expected)
        return if (ok) {
            raw.copy(integrityOk = true)
        } else {
            EntitlementState(
                freePdfXlsxExportsUsed = raw.freePdfXlsxExportsUsed,
                freeReceiptsUsed = raw.freeReceiptsUsed,
                integrityOk = false,
            )
        }
    }

    companion object {
        const val DATASTORE_NAME = "entitlement_state"

        private val KEY_PREMIUM = booleanPreferencesKey("is_premium")
        private val KEY_PLAN = stringPreferencesKey("active_plan")
        private val KEY_SOURCE = stringPreferencesKey("source")
        private val KEY_EXPIRES = longPreferencesKey("expires_at")
        private val KEY_VERIFIED = longPreferencesKey("last_verified_at")
        private val KEY_PDF = intPreferencesKey("free_pdf_xlsx_exports_used")
        private val KEY_RECEIPTS = intPreferencesKey("free_receipts_used")
        private val KEY_LICENSE = stringPreferencesKey("offline_license_payload")
        private val KEY_PURCHASE_TOKEN = stringPreferencesKey("purchase_token")
        private val KEY_HMAC = stringPreferencesKey("hmac")

        fun canonicalPayload(state: EntitlementState): String = listOf(
            state.isPremium.toString(),
            state.activePlan?.name.orEmpty(),
            state.source.name,
            (state.expiresAtEpochMillis ?: 0L).toString(),
            state.lastVerifiedAtEpochMillis.toString(),
            state.freePdfXlsxExportsUsed.toString(),
            state.freeReceiptsUsed.toString(),
            state.offlineLicensePayload,
        ).joinToString("|")
    }
}
