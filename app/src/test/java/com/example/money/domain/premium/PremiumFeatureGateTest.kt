package com.example.money.domain.premium

import com.example.money.settings.AppMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumFeatureGateTest {

    @Test
    fun personalModeNeverBlocksBusinessLimits() = runTest {
        val gate = freeGate()
        assertEquals(
            AccessDecision.Allowed,
            gate.canCreateBusinessClient(AppMode.PERSONAL, isNewClient = true, activeClientCount = 20),
        )
        assertEquals(
            AccessDecision.Allowed,
            gate.canCreateBusinessDebt(AppMode.PERSONAL, isNewDistinctDebt = true, activeBusinessDebtCount = 20),
        )
        assertTrue(gate.personalModeAlwaysFree(AppMode.PERSONAL))
    }

    @Test
    fun freeBusinessLimitsBlockSixthClientAndDebt() = runTest {
        val gate = freeGate()
        assertEquals(
            AccessDecision.Allowed,
            gate.canCreateBusinessClient(AppMode.PROFESSIONAL, true, 4),
        )
        assertTrue(
            gate.canCreateBusinessClient(AppMode.PROFESSIONAL, true, 5)
                is AccessDecision.RequiresPremium,
        )
        assertTrue(
            gate.canCreateBusinessDebt(AppMode.PROFESSIONAL, true, 5)
                is AccessDecision.RequiresPremium,
        )
        assertEquals(
            AccessDecision.Allowed,
            gate.canCreateBusinessClient(AppMode.PROFESSIONAL, isNewClient = false, activeClientCount = 9),
        )
    }

    @Test
    fun premiumUnlocksLimitsAndFreeQuotasAreEnforced() = runTest {
        val premium = premiumGate()
        assertEquals(AccessDecision.Allowed, premium.canCreateGoal(true, 8))
        assertEquals(AccessDecision.Allowed, premium.canCreateNote(10))
        assertEquals(AccessDecision.Allowed, premium.canExportPdfOrXlsx(9))
        assertEquals(AccessDecision.Allowed, premium.canShareReceipt(9))

        val free = freeGate()
        assertTrue(free.canCreateGoal(true, 2) is AccessDecision.RequiresPremium)
        assertEquals(AccessDecision.Allowed, free.canCreateGoal(false, 8))
        assertTrue(free.canCreateNote(3) is AccessDecision.RequiresPremium)
        assertEquals(AccessDecision.Allowed, free.canExportPdfOrXlsx(1))
        assertTrue(free.canExportPdfOrXlsx(2) is AccessDecision.RequiresPremium)
        assertEquals(AccessDecision.Allowed, free.canExportTxt())
        assertTrue(free.canBulkImport(AppMode.PROFESSIONAL) is AccessDecision.RequiresPremium)
        assertTrue(free.canEnableAutoMessenger(true) is AccessDecision.RequiresPremium)
        assertEquals(AccessDecision.Allowed, free.canEnableAutoMessenger(false))
        assertTrue(free.canEnableCalendarAutoSync(true) is AccessDecision.RequiresPremium)
        assertTrue(free.canEnableWidgetHideAmounts(true) is AccessDecision.RequiresPremium)
        assertTrue(free.canEnableAppLock(true) is AccessDecision.RequiresPremium)
        assertTrue(free.canUsePoliteTemplates() is AccessDecision.RequiresPremium)
        assertTrue(free.canSetCreditLimit() is AccessDecision.RequiresPremium)
        assertTrue(free.canUseMultiCurrency() is AccessDecision.RequiresPremium)
        assertTrue(free.canEnablePeerSync(true) is AccessDecision.RequiresPremium)
        assertEquals(AccessDecision.Allowed, free.canEnablePeerSync(false))
        assertTrue(free.canEnableVoiceReports(true) is AccessDecision.RequiresPremium)
        assertEquals(AccessDecision.Allowed, free.canEnableVoiceReports(false))
    }

    @Test
    fun restoreEditAndRepayAreNeverBlocked() = runTest {
        val gate = freeGate()
        assertEquals(AccessDecision.Allowed, gate.canRestoreBackup())
        assertEquals(AccessDecision.Allowed, gate.canEditExisting())
        assertEquals(AccessDecision.Allowed, gate.canRepayExisting())
    }

    private fun freeGate() = PremiumFeatureGate(entitlementProvider = { EntitlementState() })

    private fun premiumGate() = PremiumFeatureGate(
        entitlementProvider = {
            EntitlementState(
                isPremium = true,
                activePlan = SubscriptionPlan.LIFETIME,
                source = EntitlementSource.OFFLINE_LICENSE,
            )
        },
    )
}
