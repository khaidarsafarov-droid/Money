package com.example.money.data.premium

import com.example.money.domain.premium.EntitlementSource
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.OfflineLicenseResult

class OfflineLicenseActivator(
    private val store: EntitlementStore,
    private val verifier: OfflineLicenseVerifier = OfflineLicenseVerifier(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val isAvailable: Boolean
        get() = verifier.isKeyConfigured

    suspend fun activate(rawKey: String): Boolean =
        activateWithResult(rawKey) is OfflineLicenseResult.Valid

    suspend fun activateWithResult(rawKey: String): OfflineLicenseResult {
        return when (val result = verifier.verify(rawKey)) {
            is OfflineLicenseResult.Invalid -> result
            is OfflineLicenseResult.Valid -> {
                val current = store.current()
                store.saveVerified(
                    EntitlementState(
                        isPremium = true,
                        activePlan = result.payload.plan,
                        source = EntitlementSource.OFFLINE_LICENSE,
                        expiresAtEpochMillis = result.payload.expiresAtEpochMillis,
                        lastVerifiedAtEpochMillis = clock(),
                        freePdfXlsxExportsUsed = current.freePdfXlsxExportsUsed,
                        freeReceiptsUsed = current.freeReceiptsUsed,
                        offlineLicensePayload = rawKey.trim(),
                        purchaseToken = current.purchaseToken,
                    ),
                )
                result
            }
        }
    }
}
