package com.example.money.ui.home

import com.example.money.domain.model.DebtTab

internal enum class HomeBackTarget {
    None,
    CloseNote,
    NotesToMore,
    LeaveCalendar,
    LeaveWorkClients,
    TabToHome,
}

internal fun homeBackTarget(
    selectedTab: HomeTab,
    openNoteId: Long?,
    debtTab: DebtTab,
    showWorkClients: Boolean,
    tablet: Boolean,
): HomeBackTarget {
    if (openNoteId != null) return HomeBackTarget.CloseNote
    if (selectedTab == HomeTab.Notes) return HomeBackTarget.NotesToMore
    if (selectedTab == HomeTab.Debts && debtTab == DebtTab.Calendar) return HomeBackTarget.LeaveCalendar
    if (selectedTab == HomeTab.Debts && showWorkClients) return HomeBackTarget.LeaveWorkClients
    if (!tablet && selectedTab != HomeTab.Home) return HomeBackTarget.TabToHome
    return HomeBackTarget.None
}

internal fun homeShowsBackButton(target: HomeBackTarget): Boolean = when (target) {
    HomeBackTarget.None,
    HomeBackTarget.TabToHome,
    -> false
    HomeBackTarget.CloseNote,
    HomeBackTarget.NotesToMore,
    HomeBackTarget.LeaveCalendar,
    HomeBackTarget.LeaveWorkClients,
    -> true
}
