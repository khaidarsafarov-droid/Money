package com.example.money.ui.home

import com.example.money.R

/** Actions previously offered by the add sheet. Kept so leftover call sites compile. */
enum class AddAction {
    Expense,
    Deposit,
    Debt,
    Payment,
    GoalContribution,
    NewGoal,
    Note,
    Photo,
}

/** What the page plus button does. The dock no longer owns this control. */
internal enum class PagePlusAction {
    AddAnything,
    AddDebt,
    AddGoal,
    AddNote,
}

internal fun plusActionFor(tab: HomeTab): PagePlusAction = when (tab) {
    HomeTab.Home, HomeTab.Debts, HomeTab.Notes -> PagePlusAction.AddDebt
    HomeTab.Goals -> PagePlusAction.AddGoal
    HomeTab.More -> PagePlusAction.AddDebt
}

/** Home, Debts, and Goals keep a plus button. More stays clear. */
internal fun showsPageFab(tab: HomeTab, tablet: Boolean): Boolean =
    tab == HomeTab.Home || tab == HomeTab.Debts || tab == HomeTab.Goals

internal fun plusActionFor(section: HomeSection): PagePlusAction = when (section) {
    HomeSection.Home, HomeSection.Debts, HomeSection.Notes -> PagePlusAction.AddDebt
    HomeSection.Goals -> PagePlusAction.AddGoal
}

/** Sheet contents for pages that offer more than one record. Null opens a form directly. */
internal fun plusSheetActions(action: PagePlusAction): List<AddAction>? = null

internal fun plusHighlight(action: PagePlusAction): AddAction = when (action) {
    PagePlusAction.AddGoal -> AddAction.NewGoal
    PagePlusAction.AddAnything, PagePlusAction.AddDebt, PagePlusAction.AddNote -> AddAction.Debt
}

internal fun plusContentRes(action: PagePlusAction): Int = when (action) {
    PagePlusAction.AddAnything, PagePlusAction.AddDebt -> R.string.empty_debtors_action
    PagePlusAction.AddGoal -> R.string.empty_goals_action
    PagePlusAction.AddNote -> R.string.note_add_title
}
