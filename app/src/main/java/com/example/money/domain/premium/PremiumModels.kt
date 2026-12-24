package com.example.money.domain.premium

enum class PremiumFeature {
    UNLIMITED_BUSINESS_CLIENTS,
    BULK_DEBT_IMPORT,
    P2P_SYNC,
    UNLIMITED_PDF_XLSX_EXPORT,
    AUTO_MESSENGER_REMINDERS,
    CALENDAR_AUTO_SYNC,
    UNLIMITED_GOALS,
    UNLIMITED_NOTES,
    WIDGET_HIDE_AMOUNTS,
    VOICE_REPORTS,
    APP_BIOMETRIC_LOCK,
    UNLIMITED_RECONCILIATION_RECEIPT,
    OFFLINE_MULTI_CURRENCY,
    POLITE_REMINDER_TEMPLATES,
    CLIENT_CREDIT_LIMIT,
}

enum class SubscriptionPlan(
    val productId: String,
    val isSubscription: Boolean,
) {
    MONTHLY("money_premium_monthly", true),
    YEARLY("money_premium_yearly", true),
    LIFETIME("money_premium_lifetime", false),
    ;

    companion object {
        fun fromProductId(productId: String): SubscriptionPlan? =
            entries.firstOrNull { it.productId == productId }
    }
}

enum class EntitlementSource {
    NONE,
    GOOGLE_PLAY,
    RUSTORE,
    OFFLINE_LICENSE,
}

enum class PaywallSource {
    BUSINESS_CLIENTS,
    BUSINESS_DEBTS,
    BULK_IMPORT,
    PDF_XLSX_EXPORT,
    AUTO_MESSENGER,
    CALENDAR_AUTO_SYNC,
    GOALS,
    NOTES,
    WIDGET_HIDE_AMOUNTS,
    P2P_SYNC,
    VOICE_REPORTS,
    APP_LOCK,
    RECEIPT,
    MULTI_CURRENCY,
    POLITE_TEMPLATES,
    CREDIT_LIMIT,
    SETTINGS,
}

data class EntitlementState(
    val isPremium: Boolean = false,
    val activePlan: SubscriptionPlan? = null,
    val source: EntitlementSource = EntitlementSource.NONE,
    val expiresAtEpochMillis: Long? = null,
    val lastVerifiedAtEpochMillis: Long = 0L,
    val freePdfXlsxExportsUsed: Int = 0,
    val freeReceiptsUsed: Int = 0,
    val integrityOk: Boolean = true,
    val offlineLicensePayload: String = "",
    val purchaseToken: String = "",
)

sealed class AccessDecision {
    data object Allowed : AccessDecision()

    data class RequiresPremium(
        val feature: PremiumFeature,
        val source: PaywallSource,
    ) : AccessDecision()
}

object PremiumLimits {
    const val FREE_BUSINESS_CLIENTS = 5
    const val FREE_BUSINESS_DEBTS = 5
    const val FREE_PDF_XLSX_EXPORTS = 2
    const val FREE_GOALS = 2
    const val FREE_NOTES = 3
    const val FREE_RECEIPTS = 3
    const val OFFLINE_GRACE_MS = 14L * 24L * 60L * 60L * 1000L
}
