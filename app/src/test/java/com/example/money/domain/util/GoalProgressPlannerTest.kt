package com.example.money.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalProgressPlannerTest {

    @Test
    fun moneyGoal_keepsTransferAndNoteTogether() {
        val result = planGoalProgress(amountCents = 2_500L, note = "  Зарплата ", moneyGoal = true)
        val plan = (result as GoalProgressPlanResult.Ready).plan
        assertEquals(2_500L, plan.transferCents)
        assertEquals("Зарплата", plan.note)
    }

    @Test
    fun actionGoal_ignoresAmountAndKeepsTheNote() {
        val result = planGoalProgress(amountCents = 2_500L, note = "Шаг", moneyGoal = false)
        val plan = (result as GoalProgressPlanResult.Ready).plan
        assertNull(plan.transferCents)
        assertEquals("Шаг", plan.note)
    }

    @Test
    fun blankLine_isEmpty() {
        assertTrue(planGoalProgress(amountCents = null, note = "  ", moneyGoal = true) is GoalProgressPlanResult.Empty)
        assertTrue(planGoalProgress(amountCents = 0L, note = "", moneyGoal = true) is GoalProgressPlanResult.Empty)
    }
}
