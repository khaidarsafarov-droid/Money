package com.example.money.ui.goal

import com.example.money.domain.model.Expense
import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.Transfer

enum class GoalHistoryKind {
    TRANSFER,
    EXPENSE,
    ACTION,
}

data class GoalHistoryItem(
    val id: String,
    val at: Long,
    val kind: GoalHistoryKind,
    val title: String,
    val amountCents: Long?,
)

internal fun goalHistoryItems(
    goalId: Long,
    transfers: List<Transfer>,
    expenses: List<Expense>,
    actions: List<GoalAction>,
): List<GoalHistoryItem> {
    val transferItems = transfers
        .filter { it.goalId == goalId }
        .map { transfer ->
            GoalHistoryItem(
                id = "transfer-${transfer.id}",
                at = transfer.date,
                kind = GoalHistoryKind.TRANSFER,
                title = transfer.note,
                amountCents = transfer.amountCents,
            )
        }
    val expenseItems = expenses
        .filter { it.goalId == goalId }
        .map { expense ->
            GoalHistoryItem(
                id = "expense-${expense.id}",
                at = expense.date,
                kind = GoalHistoryKind.EXPENSE,
                title = expense.category.ifBlank { expense.note },
                amountCents = expense.amountCents,
            )
        }
    val actionItems = actions
        .filter { it.goalId == goalId }
        .map { action ->
            GoalHistoryItem(
                id = "action-${action.id}",
                at = action.occurredAt,
                kind = GoalHistoryKind.ACTION,
                title = action.title,
                amountCents = null,
            )
        }
    return (transferItems + expenseItems + actionItems).sortedByDescending { it.at }
}
