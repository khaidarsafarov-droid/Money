package com.example.money.domain.util

data class GoalProgressPlan(
    val transferCents: Long?,
    val note: String?,
)

sealed class GoalProgressPlanResult {
    data class Ready(val plan: GoalProgressPlan) : GoalProgressPlanResult()
    data object Empty : GoalProgressPlanResult()
}

/**
 * Decides the journal line before the repository writes it. A money amount and
 * a note are one plan, so the caller can insert both in a single transaction.
 * Goal transfers are not limited by the free wallet: each goal keeps its own
 * saved amount, and spending is checked separately against that amount.
 */
fun planGoalProgress(
    amountCents: Long?,
    note: String,
    moneyGoal: Boolean,
): GoalProgressPlanResult {
    val trimmed = note.trim()
    val transfer = if (moneyGoal) amountCents?.takeIf { it > 0L } else null
    if (transfer == null && trimmed.isEmpty()) return GoalProgressPlanResult.Empty
    return GoalProgressPlanResult.Ready(
        GoalProgressPlan(
            transferCents = transfer,
            note = trimmed.ifEmpty { null },
        ),
    )
}
