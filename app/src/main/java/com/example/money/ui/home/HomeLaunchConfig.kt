package com.example.money.ui.home

import com.example.money.R
import com.example.money.domain.model.DebtTab

data class HomeLaunchConfig(
    val openExpenseDialog: Boolean = false,
    val openQuickAddDialog: Boolean = false,
    val openAddDebtDialog: Boolean = false,
    val initialTab: HomeTab = HomeTab.Home,
    val initialDebtTab: DebtTab = DebtTab.OwesMe,
    val highlightDebtorId: Long? = null,
    val openDebtPaymentForDebtorId: Long? = null,
    val openWeeklyCheckIn: Boolean = false,
    val openQuickPaymentPicker: Boolean = false,
) {
    fun withoutOneShotActions(): HomeLaunchConfig = copy(
        openExpenseDialog = false,
        openQuickAddDialog = false,
        openAddDebtDialog = false,
        highlightDebtorId = null,
        openDebtPaymentForDebtorId = null,
        openWeeklyCheckIn = false,
        openQuickPaymentPicker = false,
    )

    fun launchSignature(): String = listOf(
        openExpenseDialog,
        openQuickAddDialog,
        openAddDebtDialog,
        initialTab.name,
        initialDebtTab.name,
        highlightDebtorId,
        openDebtPaymentForDebtorId,
        openWeeklyCheckIn,
        openQuickPaymentPicker,
    ).joinToString("|")
}

/**
 * Home leaves composition while a nested destination is visible. Re-applying the
 * launch config on every remount would reset the selected tab to Home and hide
 * the screen the user actually came from.
 */
internal fun shouldApplyHomeLaunchConfig(
    launchConfig: HomeLaunchConfig,
    lastAppliedSignature: String?,
): Boolean = lastAppliedSignature != launchConfig.launchSignature()

enum class HomeTab(val titleRes: Int) {
    Home(R.string.nav_home),
    Goals(R.string.section_goals),
    Debts(R.string.tab_debts),
    Notes(R.string.tab_notes),
    More(R.string.nav_more),
}
