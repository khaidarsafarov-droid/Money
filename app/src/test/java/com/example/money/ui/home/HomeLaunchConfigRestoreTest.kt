package com.example.money.ui.home

import com.example.money.domain.model.DebtTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLaunchConfigRestoreTest {

    @Test
    fun firstHomeCompositionAppliesLaunchConfig() {
        assertTrue(shouldApplyHomeLaunchConfig(HomeLaunchConfig(), lastAppliedSignature = null))
    }

    @Test
    fun remountAfterNestedScreenDoesNotReapplyTheSameLaunchConfig() {
        val config = HomeLaunchConfig()
        assertFalse(
            shouldApplyHomeLaunchConfig(config, lastAppliedSignature = config.launchSignature()),
        )
    }

    @Test
    fun consumingOneShotActionsIsANewLaunchSignature() {
        val launched = HomeLaunchConfig(
            initialTab = HomeTab.Debts,
            openDebtPaymentForDebtorId = 9L,
        )
        val consumed = launched.withoutOneShotActions()
        assertTrue(
            shouldApplyHomeLaunchConfig(consumed, lastAppliedSignature = launched.launchSignature()),
        )
        assertEquals(HomeTab.Debts, consumed.initialTab)
        assertEquals(DebtTab.OwesMe, consumed.initialDebtTab)
    }

    @Test
    fun aNewWidgetLaunchIsAppliedAfterThePreviousConfigWasConsumed() {
        val previous = HomeLaunchConfig().withoutOneShotActions()
        val widgetLaunch = HomeLaunchConfig(initialTab = HomeTab.Goals)
        assertTrue(
            shouldApplyHomeLaunchConfig(
                widgetLaunch,
                lastAppliedSignature = previous.launchSignature(),
            ),
        )
    }
}
