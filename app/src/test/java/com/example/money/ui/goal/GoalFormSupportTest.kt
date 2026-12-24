package com.example.money.ui.goal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class GoalFormSupportTest {

    @Test
    fun sanitizeKeepsOneSeparatorAndTwoDecimals() {
        assertEquals("12,34", sanitizeGoalAmountInput("12.345"))
        assertEquals("12,39", sanitizeGoalAmountInput("12,3,9"))
        assertEquals("1000", sanitizeGoalAmountInput("1 000"))
        assertEquals("0,5", sanitizeGoalAmountInput(",5"))
    }

    @Test
    fun parseTargetRejectsZeroAndBlank() {
        assertNull(parseGoalAmountCents(""))
        assertNull(parseGoalAmountCents("0"))
        assertEquals(1250L, parseGoalAmountCents("12,50"))
        assertEquals(0L, parseGoalAmountCents("", allowZero = true))
        assertEquals(0L, parseGoalAmountCents("0", allowZero = true))
    }

    @Test
    fun monthlyContributionUsesRemainingAmountAndMonths() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val deadline = deadlineAfterMonths(3, now)
        assertEquals(10_000L, monthlyContributionCents(30_000L, 0L, deadline, now))
        assertEquals(6_667L, monthlyContributionCents(30_000L, 10_000L, deadline, now))
        assertEquals(0L, monthlyContributionCents(10_000L, 10_000L, deadline, now))
    }

    @Test
    fun displayGroupsThousandsWithSpaces() {
        assertEquals("1\u00A0000", formatGoalAmountDisplay("1000"))
        assertEquals("12\u00A0345,67", formatGoalAmountDisplay("12345,67"))
    }
}
