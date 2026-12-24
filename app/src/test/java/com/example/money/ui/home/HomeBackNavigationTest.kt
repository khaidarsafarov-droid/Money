package com.example.money.ui.home

import com.example.money.domain.model.DebtTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeBackNavigationTest {

    @Test
    fun rootHomeHasNoBackTarget() {
        val target = homeBackTarget(
            selectedTab = HomeTab.Home,
            openNoteId = null,
            debtTab = DebtTab.OwesMe,
            showWorkClients = false,
            tablet = false,
        )
        assertEquals(HomeBackTarget.None, target)
        assertFalse(homeShowsBackButton(target))
    }

    @Test
    fun nestedHomeStatesShowBackAndUnwindInOrder() {
        assertEquals(
            HomeBackTarget.CloseNote,
            homeBackTarget(HomeTab.Notes, 7L, DebtTab.OwesMe, false, tablet = false),
        )
        assertEquals(
            HomeBackTarget.NotesToMore,
            homeBackTarget(HomeTab.Notes, null, DebtTab.OwesMe, false, tablet = false),
        )
        assertEquals(
            HomeBackTarget.LeaveCalendar,
            homeBackTarget(HomeTab.Debts, null, DebtTab.Calendar, false, tablet = false),
        )
        assertEquals(
            HomeBackTarget.LeaveWorkClients,
            homeBackTarget(HomeTab.Debts, null, DebtTab.OwesMe, true, tablet = false),
        )
        assertEquals(
            HomeBackTarget.TabToHome,
            homeBackTarget(HomeTab.More, null, DebtTab.OwesMe, false, tablet = false),
        )
        assertFalse(homeShowsBackButton(HomeBackTarget.TabToHome))
        assertFalse(
            homeShowsBackButton(
                homeBackTarget(HomeTab.Debts, null, DebtTab.OwesMe, false, tablet = false),
            ),
        )
        assertFalse(
            homeShowsBackButton(
                homeBackTarget(HomeTab.Goals, null, DebtTab.OwesMe, false, tablet = false),
            ),
        )
        assertTrue(homeShowsBackButton(HomeBackTarget.NotesToMore))
    }

    @Test
    fun tabletRootSectionsDoNotForceTabBack() {
        assertEquals(
            HomeBackTarget.None,
            homeBackTarget(HomeTab.Debts, null, DebtTab.OwesMe, false, tablet = true),
        )
        assertEquals(
            HomeBackTarget.LeaveCalendar,
            homeBackTarget(HomeTab.Debts, null, DebtTab.Calendar, false, tablet = true),
        )
    }
}
