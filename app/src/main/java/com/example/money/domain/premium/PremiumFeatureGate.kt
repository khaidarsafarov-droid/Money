package com.example.money.domain.premium

import com.example.money.settings.AppMode

/**
 * Entitlement & feature access gate.
 *
 * All Daftar features are 100% free for every user (unlimited debts, clients, goals, notes,
 * PDF/CSV/Excel/JSON export, reminders, widgets, backups, themes, receipt branding, multi-currency,
 * app lock, P2P sync, voice reports). Paid entitlement ([isAdFree]) only removes ads.
 */
class PremiumFeatureGate(
    private val entitlementProvider: suspend () -> EntitlementState,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun snapshot(): EntitlementState = entitlementProvider()

    /** True when the user owns the one-time "Remove Ads" purchase or an active legacy plan. */
    suspend fun isAdFree(): Boolean = snapshot().isAdFree(clock())

    /** Alias retained for entitlement reconciliation & legacy callers; reflects ad-free status. */
    suspend fun isPremium(): Boolean = isAdFree()

    suspend fun decideFeature(feature: PremiumFeature, source: PaywallSource): AccessDecision =
        AccessDecision.Allowed

    suspend fun canCreateBusinessClient(
        appMode: AppMode,
        isNewClient: Boolean,
        activeClientCount: Int,
    ): AccessDecision = AccessDecision.Allowed

    suspend fun canCreateBusinessDebt(
        appMode: AppMode,
        isNewDistinctDebt: Boolean,
        activeBusinessDebtCount: Int,
    ): AccessDecision = AccessDecision.Allowed

    suspend fun canBulkImport(appMode: AppMode): AccessDecision = AccessDecision.Allowed

    suspend fun canExportPdfOrXlsx(usedFreeExports: Int): AccessDecision = AccessDecision.Allowed

    fun canExportTxt(): AccessDecision = AccessDecision.Allowed

    suspend fun canEnableAutoMessenger(turningOn: Boolean): AccessDecision = AccessDecision.Allowed

    suspend fun canEnableCalendarAutoSync(turningOn: Boolean): AccessDecision = AccessDecision.Allowed

    suspend fun canCreateGoal(isNewGoal: Boolean, activeGoalCount: Int): AccessDecision =
        AccessDecision.Allowed

    suspend fun canCreateNote(activeNoteCount: Int): AccessDecision = AccessDecision.Allowed

    suspend fun canShareReceipt(usedFreeReceipts: Int): AccessDecision = AccessDecision.Allowed

    suspend fun canEnableWidgetHideAmounts(turningOn: Boolean): AccessDecision =
        AccessDecision.Allowed

    suspend fun canEnablePeerSync(turningOn: Boolean): AccessDecision = AccessDecision.Allowed

    suspend fun canEnableVoiceReports(turningOn: Boolean): AccessDecision = AccessDecision.Allowed

    suspend fun canEnableAppLock(turningOn: Boolean): AccessDecision = AccessDecision.Allowed

    suspend fun canUseMultiCurrency(): AccessDecision = AccessDecision.Allowed

    suspend fun canUsePoliteTemplates(): AccessDecision = AccessDecision.Allowed

    suspend fun canSetCreditLimit(): AccessDecision = AccessDecision.Allowed

    fun canRestoreBackup(): AccessDecision = AccessDecision.Allowed

    fun canEditExisting(): AccessDecision = AccessDecision.Allowed

    fun canRepayExisting(): AccessDecision = AccessDecision.Allowed

    fun personalModeAlwaysFree(appMode: AppMode): Boolean = appMode == AppMode.PERSONAL
}

fun EntitlementState.isAdFree(nowEpochMillis: Long): Boolean =
    isEffectivelyPremium(nowEpochMillis)

fun EntitlementState.isEffectivelyPremium(nowEpochMillis: Long): Boolean {
    if (!integrityOk || !isPremium) return false
    if (activePlan == SubscriptionPlan.LIFETIME) return true
    val expires = expiresAtEpochMillis ?: return true
    return nowEpochMillis <= expires + PremiumLimits.OFFLINE_GRACE_MS
}
