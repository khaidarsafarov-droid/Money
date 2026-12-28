package com.example.money.domain.premium

import com.example.money.settings.AppMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumFeatureGateTest {

    @Test
    fun allAppFeaturesAreUnlockedForFreeUsers() = runTest {
        val free = freeGate()
        assertFalse(free.isAdFree())

        assertEquals(
            AccessDecision.Allowed,
            free.canCreateBusinessClient(AppMode.PERSONAL, isNewClient = true, activeClientCount = 50),
        )
        assertEquals(
            AccessDecision.Allowed,
            free.canCreateBusinessClient(AppMode.PROFESSIONAL, isNewClient = true, activeClientCount = 50),
        )
        assertEquals(
            AccessDecision.Allowed,
            free.canCreateBusinessDebt(AppMode.PROFESSIONAL, isNewDistinctDebt = true, activeBusinessDebtCount = 50),
        )
        assertEquals(AccessDecision.Allowed, free.canCreateGoal(isNewGoal = true, activeGoalCount = 20))
        assertEquals(AccessDecision.Allowed, free.canCreateNote(activeNoteCount = 20))
        assertEquals(AccessDecision.Allowed, free.canExportPdfOrXlsx(usedFreeExports = 100))
        assertEquals(AccessDecision.Allowed, free.canExportTxt())
        assertEquals(AccessDecision.Allowed, free.canShareReceipt(usedFreeReceipts = 100))
        assertEquals(AccessDecision.Allowed, free.canBulkImport(AppMode.PROFESSIONAL))
        assertEquals(AccessDecision.Allowed, free.canEnableAutoMessenger(turningOn = true))
        assertEquals(AccessDecision.Allowed, free.canEnableCalendarAutoSync(turningOn = true))
        assertEquals(AccessDecision.Allowed, free.canEnableWidgetHideAmounts(turningOn = true))
        assertEquals(AccessDecision.Allowed, free.canEnableAppLock(turningOn = true))
        assertEquals(AccessDecision.Allowed, free.canUsePoliteTemplates())
        assertEquals(AccessDecision.Allowed, free.canSetCreditLimit())
        assertEquals(AccessDecision.Allowed, free.canUseMultiCurrency())
        assertEquals(AccessDecision.Allowed, free.canEnablePeerSync(turningOn = true))
        assertEquals(AccessDecision.Allowed, free.canEnableVoiceReports(turningOn = true))
        assertEquals(AccessDecision.Allowed, free.canRestoreBackup())
        assertEquals(AccessDecision.Allowed, free.canEditExisting())
        assertEquals(AccessDecision.Allowed, free.canRepayExisting())
        assertTrue(free.personalModeAlwaysFree(AppMode.PERSONAL))

        for (feature in PremiumFeature.entries) {
            assertEquals(AccessDecision.Allowed, free.decideFeature(feature, PaywallSource.SETTINGS))
        }
    }

    @Test
    fun oneTimeRemoveAdsAndLegacySubscriptionsGrantAdFree() = runTest {
        val now = 1_750_000_000_000L
        val lifetimeGate = PremiumFeatureGate(
            entitlementProvider = {
                EntitlementState(
                    isPremium = true,
                    activePlan = SubscriptionPlan.LIFETIME,
                    source = EntitlementSource.GOOGLE_PLAY,
                )
            },
            clock = { now },
        )
        assertTrue(lifetimeGate.isAdFree())

        val legacyMonthlyGate = PremiumFeatureGate(
            entitlementProvider = {
                EntitlementState(
                    isPremium = true,
                    activePlan = SubscriptionPlan.MONTHLY,
                    source = EntitlementSource.GOOGLE_PLAY,
                    expiresAtEpochMillis = now + 86_400_000L,
                )
            },
            clock = { now },
        )
        assertTrue(legacyMonthlyGate.isAdFree())

        val legacyYearlyGate = PremiumFeatureGate(
            entitlementProvider = {
                EntitlementState(
                    isPremium = true,
                    activePlan = SubscriptionPlan.YEARLY,
                    source = EntitlementSource.GOOGLE_PLAY,
                    expiresAtEpochMillis = now + 86_400_000L,
                )
            },
            clock = { now },
        )
        assertTrue(legacyYearlyGate.isAdFree())
    }

    private fun freeGate() = PremiumFeatureGate(entitlementProvider = { EntitlementState() })
}
