package com.example.money.domain.premium

data class OfflineLicensePayload(
    val version: Int = 1,
    val plan: SubscriptionPlan,
    val issuedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long? = null,
    val subject: String = "",
)

sealed class OfflineLicenseResult {
    data class Valid(val payload: OfflineLicensePayload) : OfflineLicenseResult()
    data class Invalid(val reason: String) : OfflineLicenseResult()
}
