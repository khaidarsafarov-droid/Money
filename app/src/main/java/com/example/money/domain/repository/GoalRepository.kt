package com.example.money.domain.repository

import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import kotlinx.coroutines.flow.Flow

interface GoalRepository {

    fun observeAllGoals(): Flow<List<SavingsGoal>>

    fun observeActions(): Flow<List<GoalAction>>

    suspend fun addGoal(
        name: String,
        targetAmountCents: Long,
        deadlineMillis: Long? = null,
        kind: GoalKind = GoalKind.MONEY,
        currency: String = "USD",
    ): Long

    suspend fun updateGoal(goal: SavingsGoal)

    suspend fun deleteGoal(goal: SavingsGoal)

    /** Puts a trashed goal back and enqueues it with a newer logical clock. */
    suspend fun restoreFromTrash(id: Long)

    fun stageDelete(goal: SavingsGoal)

    fun unstageDelete(id: Long)

    fun hasStagedDeletes(): Boolean

    fun stagedGoals(): List<SavingsGoal>

    suspend fun commitStagedDeletes()

    suspend fun addAction(
        goalId: Long,
        title: String,
        completed: Boolean = false,
        occurredAt: Long = System.currentTimeMillis(),
    ): Long

    suspend fun setActionCompleted(actionId: Long, completed: Boolean)

    suspend fun deleteAction(actionId: Long)
}
