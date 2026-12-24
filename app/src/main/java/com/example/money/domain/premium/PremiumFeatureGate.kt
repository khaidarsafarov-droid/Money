package com.example.money.domain.premium

import com.example.money.settings.AppMode

/**
 * Pure entitlement checks. Personal mode, repayments, editing existing records,
 * and backup restore are never blocked.
 */
class PremiumFeatureGate(
    private val entitlementProvider: suspend () -> EntitlementState,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun snapshot(): EntitlementState = entitlementProvider()

    suspend fun isPremium(): Boolean = snapshot().isEffectivelyPremium(clock())

    suspend fun decideFeature(feature: PremiumFeature, source: PaywallSource): AccessDecision =
        if (isPremium()) AccessDecision.Allowed else AccessDecision.RequiresPremium(feature, source)

    suspend fun canCreateBusinessClient(
        appMode: AppMode,
        isNewClient: Boolean,
        activeClientCount: Int,
    ): AccessDecision {
        if (appMode != AppMode.PROFESSIONAL || !isNewClient) return AccessDecision.Allowed
        if (isPremium() || activeClientCount < PremiumLimits.FREE_BUSINESS_CLIENTS) {
            return AccessDecision.Allowed
        }
        return AccessDecision.RequiresPremium(
            PremiumFeature.UNLIMITED_BUSINESS_CLIENTS,
            PaywallSource.BUSINESS_CLIENTS,
        )
    }

    suspend fun canCreateBusinessDebt(
        appMode: AppMode,
        isNewDistinctDebt: Boolean,
        activeBusinessDebtCount: Int,
    ): AccessDecision {
        if (appMode != AppMode.PROFESSIONAL || !isNewDistinctDebt) return AccessDecision.Allowed
        if (isPremium() || activeBusinessDebtCount < PremiumLimits.FREE_BUSINESS_DEBTS) {
            return AccessDecision.Allowed
        }
        return AccessDecision.RequiresPremium(
            PremiumFeature.UNLIMITED_BUSINESS_CLIENTS,
            PaywallSource.BUSINESS_DEBTS,
        )
    }

    suspend fun canBulkImport(appMode: AppMode): AccessDecision {
        if (appMode != AppMode.PROFESSIONAL) return AccessDecision.Allowed
        return decideFeature(PremiumFeature.BULK_DEBT_IMPORT, PaywallSource.BULK_IMPORT)
    }

    suspend fun canExportPdfOrXlsx(usedFreeExports: Int): AccessDecision {
        if (isPremium() || usedFreeExports < PremiumLimits.FREE_PDF_XLSX_EXPORTS) {
            return AccessDecision.Allowed
        }
        return AccessDecision.RequiresPremium(
            PremiumFeature.UNLIMITED_PDF_XLSX_EXPORT,
            PaywallSource.PDF_XLSX_EXPORT,
        )
    }

    fun canExportTxt(): AccessDecision = AccessDecision.Allowed

    suspend fun canEnableAutoMessenger(turningOn: Boolean): AccessDecision {
        if (!turningOn) return AccessDecision.Allowed
        return decideFeature(PremiumFeature.AUTO_MESSENGER_REMINDERS, PaywallSource.AUTO_MESSENGER)
    }

    suspend fun canEnableCalendarAutoSync(turningOn: Boolean): AccessDecision {
        if (!turningOn) return AccessDecision.Allowed
        return decideFeature(PremiumFeature.CALENDAR_AUTO_SYNC, PaywallSource.CALENDAR_AUTO_SYNC)
    }

    suspend fun canCreateGoal(isNewGoal: Boolean, activeGoalCount: Int): AccessDecision {
        if (!isNewGoal) return AccessDecision.Allowed
        if (isPremium() || activeGoalCount < PremiumLimits.FREE_GOALS) return AccessDecision.Allowed
        return AccessDecision.RequiresPremium(PremiumFeature.UNLIMITED_GOALS, PaywallSource.GOALS)
    }

    suspend fun canCreateNote(activeNoteCount: Int): AccessDecision {
        if (isPremium() || activeNoteCount < PremiumLimits.FREE_NOTES) return AccessDecision.Allowed
        return AccessDecision.RequiresPremium(PremiumFeature.UNLIMITED_NOTES, PaywallSource.NOTES)
    }

    suspend fun canShareReceipt(usedFreeReceipts: Int): AccessDecision {
        if (isPremium() || usedFreeReceipts < PremiumLimits.FREE_RECEIPTS) {
            return AccessDecision.Allowed
        }
        return AccessDecision.RequiresPremium(
            PremiumFeature.UNLIMITED_RECONCILIATION_RECEIPT,
            PaywallSource.RECEIPT,
        )
    }

    suspend fun canEnableWidgetHideAmounts(turningOn: Boolean): AccessDecision {
        if (!turningOn) return AccessDecision.Allowed
        return decideFeature(PremiumFeature.WIDGET_HIDE_AMOUNTS, PaywallSource.WIDGET_HIDE_AMOUNTS)
    }

    suspend fun canEnablePeerSync(turningOn: Boolean): AccessDecision {
        if (!turningOn) return AccessDecision.Allowed
        return decideFeature(PremiumFeature.P2P_SYNC, PaywallSource.P2P_SYNC)
    }

    suspend fun canEnableVoiceReports(turningOn: Boolean): AccessDecision {
        if (!turningOn) return AccessDecision.Allowed
        return decideFeature(PremiumFeature.VOICE_REPORTS, PaywallSource.VOICE_REPORTS)
    }

    suspend fun canEnableAppLock(turningOn: Boolean): AccessDecision {
        if (!turningOn) return AccessDecision.Allowed
        return decideFeature(PremiumFeature.APP_BIOMETRIC_LOCK, PaywallSource.APP_LOCK)
    }

    suspend fun canUseMultiCurrency(): AccessDecision =
        decideFeature(PremiumFeature.OFFLINE_MULTI_CURRENCY, PaywallSource.MULTI_CURRENCY)

    suspend fun canUsePoliteTemplates(): AccessDecision =
        decideFeature(PremiumFeature.POLITE_REMINDER_TEMPLATES, PaywallSource.POLITE_TEMPLATES)

    suspend fun canSetCreditLimit(): AccessDecision =
        decideFeature(PremiumFeature.CLIENT_CREDIT_LIMIT, PaywallSource.CREDIT_LIMIT)

    fun canRestoreBackup(): AccessDecision = AccessDecision.Allowed

    fun canEditExisting(): AccessDecision = AccessDecision.Allowed

    fun canRepayExisting(): AccessDecision = AccessDecision.Allowed

    fun personalModeAlwaysFree(appMode: AppMode): Boolean = appMode == AppMode.PERSONAL
}

fun EntitlementState.isEffectivelyPremium(nowEpochMillis: Long): Boolean {
    if (!integrityOk || !isPremium || source == EntitlementSource.NONE) return false
    return when (source) {
        EntitlementSource.OFFLINE_LICENSE -> {
            expiresAtEpochMillis == null || nowEpochMillis <= expiresAtEpochMillis
        }
        EntitlementSource.GOOGLE_PLAY, EntitlementSource.RUSTORE -> {
            if (activePlan?.isSubscription != true) return true
            val expiry = expiresAtEpochMillis
            if (expiry != null && nowEpochMillis <= expiry) return true
            lastVerifiedAtEpochMillis > 0L &&
                nowEpochMillis - lastVerifiedAtEpochMillis <= PremiumLimits.OFFLINE_GRACE_MS
        }
        EntitlementSource.NONE -> false
    }
}
