package com.example.money.navigation

import android.content.Intent
import android.net.Uri
import com.example.money.domain.model.DebtTab
import com.example.money.ui.home.HomeTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class AppIntentsTest {

    @Test
    fun parseLaunchConfig_opensDebtFromMoneyDeepLink() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("money://debt/42"))

        val config = AppIntents.parseLaunchConfig(intent)

        assertEquals(HomeTab.Debts, config.initialTab)
        assertEquals(42L, config.highlightDebtorId)
    }

    @Test
    fun parseLaunchConfig_ignoresInvalidDebtDeepLink() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("money://debt/not-a-number"))

        val config = AppIntents.parseLaunchConfig(intent)

        assertNull(config.highlightDebtorId)
    }

    @Test
    fun parseLaunchConfig_opensOwesMeDebts() {
        val config = AppIntents.parseLaunchConfig(
            Intent().putExtra(AppIntents.EXTRA_ACTION, AppIntents.ACTION_OPEN_OWES_ME),
        )

        assertEquals(HomeTab.Debts, config.initialTab)
        assertEquals(DebtTab.OwesMe, config.initialDebtTab)
    }

    @Test
    fun parseLaunchConfig_opensIOweDebts() {
        val config = AppIntents.parseLaunchConfig(
            Intent().putExtra(AppIntents.EXTRA_ACTION, AppIntents.ACTION_OPEN_I_OWE),
        )

        assertEquals(HomeTab.Debts, config.initialTab)
        assertEquals(DebtTab.IOwe, config.initialDebtTab)
    }

    @Test
    fun parseLaunchConfig_addExpenseOpensQuickAdd() {
        val config = AppIntents.parseLaunchConfig(
            Intent().putExtra(AppIntents.EXTRA_ACTION, AppIntents.ACTION_ADD_EXPENSE),
        )

        assertEquals(true, config.openQuickAddDialog)
        assertEquals(false, config.openExpenseDialog)
    }

    @Test
    fun parseLaunchConfig_addDebtOpensTheDebtDialog() {
        val config = AppIntents.parseLaunchConfig(
            Intent().putExtra(AppIntents.EXTRA_ACTION, AppIntents.ACTION_ADD_DEBT),
        )

        assertEquals(true, config.openAddDebtDialog)
        assertEquals(false, config.openQuickAddDialog)
        assertEquals(false, config.withoutOneShotActions().openAddDebtDialog)
    }

    @Test
    fun parseLaunchConfig_opensGoalsTab() {
        val config = AppIntents.parseLaunchConfig(
            Intent().putExtra(AppIntents.EXTRA_ACTION, AppIntents.ACTION_OPEN_GOALS),
        )

        assertEquals(HomeTab.Goals, config.initialTab)
    }

    @Test
    fun parseLaunchConfig_quickPaymentOpensDebts() {
        val config = AppIntents.parseLaunchConfig(
            Intent().putExtra(AppIntents.EXTRA_ACTION, AppIntents.ACTION_QUICK_PAYMENT),
        )

        assertEquals(HomeTab.Debts, config.initialTab)
        assertEquals(true, config.openQuickPaymentPicker)
        assertEquals(false, config.withoutOneShotActions().openQuickPaymentPicker)
    }
}
