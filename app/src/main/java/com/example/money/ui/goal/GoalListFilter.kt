package com.example.money.ui.goal

import com.example.money.domain.model.SavingsGoal

enum class GoalListFilter {
    ACTIVE,
    COMPLETED,
}

internal fun filterGoals(goals: List<SavingsGoal>, filter: GoalListFilter): List<SavingsGoal> =
    when (filter) {
        GoalListFilter.ACTIVE -> goals.filter { !it.isCompleted }
        GoalListFilter.COMPLETED -> goals.filter { it.isCompleted }
    }
