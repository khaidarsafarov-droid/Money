package com.example.money.domain.model

sealed class GoalProgressResult {
    data object Saved : GoalProgressResult()
    data object Missing : GoalProgressResult()
}
