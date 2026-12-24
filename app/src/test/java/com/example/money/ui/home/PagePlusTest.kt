package com.example.money.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PagePlusTest {

    @Test
    fun eachPageHasItsOwnPlusAction() {
        assertEquals(PagePlusAction.AddDebt, plusActionFor(HomeTab.Home))
        assertEquals(PagePlusAction.AddDebt, plusActionFor(HomeTab.Notes))
        assertEquals(PagePlusAction.AddDebt, plusActionFor(HomeTab.Debts))
        assertEquals(PagePlusAction.AddGoal, plusActionFor(HomeTab.Goals))
        assertEquals(PagePlusAction.AddDebt, plusActionFor(HomeTab.More))

        assertEquals(PagePlusAction.AddDebt, plusActionFor(HomeSection.Home))
        assertEquals(PagePlusAction.AddDebt, plusActionFor(HomeSection.Notes))
        assertEquals(PagePlusAction.AddDebt, plusActionFor(HomeSection.Debts))
        assertEquals(PagePlusAction.AddGoal, plusActionFor(HomeSection.Goals))
    }

    @Test
    fun plusOpensAFormDirectly() {
        assertNull(plusSheetActions(PagePlusAction.AddDebt))
        assertNull(plusSheetActions(PagePlusAction.AddGoal))
        assertNull(plusSheetActions(PagePlusAction.AddNote))
        assertNull(plusSheetActions(PagePlusAction.AddAnything))
    }

    @Test
    fun plusStaysOffMoreOnPhone() {
        assertTrue(showsPageFab(HomeTab.Home, tablet = false))
        assertTrue(showsPageFab(HomeTab.Home, tablet = true))
        assertFalse(showsPageFab(HomeTab.More, tablet = false))
        assertTrue(showsPageFab(HomeTab.Debts, tablet = false))
        assertTrue(showsPageFab(HomeTab.Goals, tablet = false))
        assertFalse(showsPageFab(HomeTab.Notes, tablet = false))
        assertFalse(showsPageFab(HomeTab.More, tablet = true))
    }
}
