package com.example.money.ui.goal

import com.example.money.domain.model.Expense
import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.model.Transfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3GoalsTest {

    @Test
    fun filterGoalsSplitsActiveAndCompleted() {
        val active = goal(id = 1, current = 10, target = 100)
        val done = goal(id = 2, current = 100, target = 100)
        assertEquals(listOf(active), filterGoals(listOf(active, done), GoalListFilter.ACTIVE))
        assertEquals(listOf(done), filterGoals(listOf(active, done), GoalListFilter.COMPLETED))
    }

    @Test
    fun goalHistoryMergesTransfersExpensesAndActions() {
        val items = goalHistoryItems(
            goalId = 7,
            transfers = listOf(
                Transfer(id = 1, amountCents = 500, date = 30, goalId = 7),
                Transfer(id = 2, amountCents = 100, date = 10, goalId = 8),
            ),
            expenses = listOf(Expense(id = 3, amountCents = 200, category = "Еда", date = 20, goalId = 7)),
            actions = listOf(GoalAction(id = 4, goalId = 7, title = "Шаг", occurredAt = 40)),
        )
        assertEquals(listOf("action-4", "transfer-1", "expense-3"), items.map { it.id })
        assertEquals(GoalHistoryKind.ACTION, items.first().kind)
    }

    @Test
    fun myGoalHubHasPlanMotivationAndProgressTabs() {
        assertEquals(
            listOf(GoalHubTab.PLAN, GoalHubTab.MOTIVATION, GoalHubTab.PROGRESS),
            GoalHubTab.entries,
        )
        assertTrue(GoalHubTab.entries.size == 3)
    }

    private fun goal(id: Long, current: Long, target: Long) = SavingsGoal(
        id = id,
        name = "Цель $id",
        targetAmountCents = target,
        currentAmountCents = current,
        updatedAt = 1L,
        kind = GoalKind.MONEY,
    )
}
