@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.money.data.repository

import androidx.room.withTransaction
import com.example.money.data.local.AppDatabase
import com.example.money.data.local.dao.ExpenseDao
import com.example.money.data.local.dao.GoalActionDao
import com.example.money.data.local.dao.SavingsGoalDao
import com.example.money.data.local.dao.TransferDao
import com.example.money.data.local.entity.GoalActionEntity
import com.example.money.data.local.entity.SavingsGoalEntity
import com.example.money.data.local.entity.SyncTombstoneRecordEntity
import com.example.money.data.mapper.toDomain
import com.example.money.data.mapper.toEntity
import com.example.money.data.sync.SyncQueueRecorder
import com.example.money.data.sync.SyncWriteGuard
import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.GoalProgressResult
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.model.Transfer
import com.example.money.domain.repository.GoalRepository
import com.example.money.domain.util.GlobalFinanceEngine
import com.example.money.domain.util.GoalProgressPlanResult
import com.example.money.domain.util.planGoalProgress
import com.example.money.domain.util.StagedDeletes
import com.example.money.settings.AppMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class GoalRepositoryImpl(
    private val database: AppDatabase,
    private val savingsGoalDao: SavingsGoalDao,
    private val transferDao: TransferDao,
    private val expenseDao: ExpenseDao,
    private val goalActionDao: GoalActionDao,
    private val syncQueueRecorder: SyncQueueRecorder,
    private val appMode: Flow<AppMode>,
) : GoalRepository {

    private val stagedDeletes = StagedDeletes<SavingsGoal>()

    override fun observeAllGoals(): Flow<List<SavingsGoal>> =
        stagedDeletes.excluding(observeStoredGoals()) { it.id }

    override fun observeGoal(id: Long): Flow<SavingsGoal?> =
        observeAllGoals().map { goals -> goals.find { it.id == id } }.distinctUntilChanged()

    private fun observeStoredGoals(): Flow<List<SavingsGoal>> =
        appMode.map { it.name }.distinctUntilChanged().flatMapLatest { mode ->
        combine(
            savingsGoalDao.observeAllGoals(mode),
            transferDao.observeGoalTransferTotals(mode),
            expenseDao.observeGoalExpenseTotals(mode),
            goalActionDao.observeAll(mode),
        ) { goals, totals, spent, actions ->
            val allocatedByGoal = totals.associate { row -> row.goalId to row.totalAmount }
            val spentByGoal = spent.associate { row -> row.goalId to row.totalAmount }
            val actionsByGoal = actions.groupBy { it.goalId }
            goals.map { entity ->
                val steps = actionsByGoal[entity.id].orEmpty()
                entity.toDomain().copy(
                    currentAmountCents = GlobalFinanceEngine.goalNetCents(
                        transferCents = allocatedByGoal[entity.id] ?: 0L,
                        expenseCents = spentByGoal[entity.id] ?: 0L,
                    ),
                    actionDone = steps.count { it.completed },
                    actionTotal = steps.size,
                )
            }
        }
        }

    override fun observeActions(): Flow<List<GoalAction>> =
        appMode.map { it.name }.distinctUntilChanged().flatMapLatest { mode ->
            goalActionDao.observeAll(mode)
        }.map { rows -> rows.map { it.toDomain() } }

    override suspend fun addGoal(
        name: String,
        targetAmountCents: Long,
        deadlineMillis: Long?,
        kind: GoalKind,
        currency: String,
    ): Long = SyncWriteGuard.withWriteLock {
        val now = System.currentTimeMillis()
        val code = currency.ifBlank { "USD" }
        val id = savingsGoalDao.insert(
            SavingsGoalEntity(
                name = name.trim(),
                mode = appMode.first().name,
                targetAmountCents = targetAmountCents,
                currentAmountCents = 0L,
                currency = code,
                currencyCode = code,
                deadlineMillis = deadlineMillis,
                updatedAt = now,
                kind = kind.name,
            ),
        )
        savingsGoalDao.getGoalById(id)?.let { syncQueueRecorder.recordGoal(it) }
        id
    }

    override suspend fun updateGoal(goal: SavingsGoal) {
        SyncWriteGuard.withWriteLock {
            val now = System.currentTimeMillis()
            val existing = savingsGoalDao.getGoalById(goal.id) ?: return@withWriteLock
            val entity = existing.copy(
                name = goal.name.trim(),
                targetAmountCents = goal.targetAmountCents,
                currentAmountCents = existing.currentAmountCents,
                currency = goal.currency,
                currencyCode = goal.currency.ifBlank { existing.currencyCode },
                deadlineMillis = goal.deadlineMillis,
                updatedAt = now,
                kind = goal.kind.name,
                logicalClock = existing.logicalClock + 1,
                updatedAtUtc = now,
            )
            savingsGoalDao.update(entity)
            syncQueueRecorder.recordGoal(entity)
        }
    }

    override fun stageDelete(goal: SavingsGoal) {
        stagedDeletes.stage(goal.id, goal)
    }

    override fun unstageDelete(id: Long) {
        stagedDeletes.unstage(id)
    }

    override fun hasStagedDeletes(): Boolean = !stagedDeletes.isEmpty()

    override fun stagedGoals(): List<SavingsGoal> = stagedDeletes.snapshot()

    override suspend fun commitStagedDeletes() {
        stagedDeletes.snapshot().forEach { goal ->
            deleteGoal(goal)
            stagedDeletes.unstage(goal.id)
        }
    }

    override suspend fun deleteGoal(goal: SavingsGoal) {
        SyncWriteGuard.withWriteLock {
            database.withTransaction {
                val existing = savingsGoalDao.getGoalById(goal.id) ?: return@withTransaction
                val now = System.currentTimeMillis()
                val transfers = transferDao.getByGoalId(existing.id)
                val expenses = expenseDao.getByGoalId(existing.id)
                val actions = goalActionDao.getByGoalId(existing.id)
                transfers.forEach { transferDao.delete(it) }
                expenses.forEach { expenseDao.delete(it) }
                actions.forEach { goalActionDao.deleteById(it.id) }
                val tombstoneClock = existing.logicalClock + 1
                val marked = existing.copy(
                    updatedAt = now,
                    updatedAtUtc = now,
                    logicalClock = tombstoneClock,
                    isDeleted = true,
                )
                database.ledgerDao().upsertTombstone(
                    SyncTombstoneRecordEntity(
                        entityType = "GOAL",
                        entityId = existing.syncId,
                        deletedAtUtc = now,
                        logicalClock = tombstoneClock,
                        originDeviceId = existing.originDeviceId,
                    ),
                )
                savingsGoalDao.delete(existing)
                transfers.forEach { syncQueueRecorder.recordTransfer(it, deleted = true) }
                expenses.forEach { syncQueueRecorder.recordExpense(it, deleted = true) }
                actions.forEach { action ->
                    syncQueueRecorder.recordGoalAction(action, existing.syncId, deleted = true)
                }
                syncQueueRecorder.recordGoal(marked, deleted = true)
            }
        }
    }

    override suspend fun restoreFromTrash(id: Long) {
        SyncWriteGuard.withWriteLock {
            database.withTransaction {
                val now = System.currentTimeMillis()
                savingsGoalDao.restore(id, now)
                val restored = savingsGoalDao.getGoalById(id) ?: return@withTransaction
                syncQueueRecorder.recordGoal(restored)
            }
        }
    }

    override suspend fun recordProgress(
        goalId: Long,
        amountCents: Long?,
        note: String,
        occurredAt: Long,
    ): GoalProgressResult = SyncWriteGuard.withWriteLock {
        database.withTransaction {
            val goal = savingsGoalDao.getGoalById(goalId) ?: return@withTransaction GoalProgressResult.Missing
            val modeName = appMode.first().name
            when (
                val planned = planGoalProgress(
                    amountCents = amountCents,
                    note = note,
                    moneyGoal = goal.kind == GoalKind.MONEY.name,
                )
            ) {
                GoalProgressPlanResult.Empty -> GoalProgressResult.Saved
                is GoalProgressPlanResult.Ready -> {
                    planned.plan.transferCents?.let { cents ->
                        val id = transferDao.insert(
                            Transfer(
                                amountCents = cents,
                                date = occurredAt,
                                isConfirmed = true,
                                goalId = goalId,
                                mode = AppMode.fromStored(modeName),
                            ).toEntity().copy(goalSyncId = goal.syncId),
                        )
                        transferDao.getById(id)?.let { syncQueueRecorder.recordTransfer(it) }
                    }
                    planned.plan.note?.let { title ->
                        val now = System.currentTimeMillis()
                        val actionId = goalActionDao.insert(
                            GoalActionEntity(
                                goalId = goalId,
                                title = title,
                                completed = true,
                                sortOrder = goalActionDao.maxSortOrder(goalId) + 1,
                                occurredAt = occurredAt,
                                updatedAt = now,
                            ),
                        )
                        goalActionDao.getById(actionId)?.let { action ->
                            syncQueueRecorder.recordGoalAction(action, goal.syncId)
                        }
                    }
                    GoalProgressResult.Saved
                }
            }
        }
    }

    override suspend fun addAction(
        goalId: Long,
        title: String,
        completed: Boolean,
        occurredAt: Long,
    ): Long =
        SyncWriteGuard.withWriteLock {
            val trimmed = title.trim()
            if (trimmed.isEmpty()) return@withWriteLock 0L
            val goalSyncId = savingsGoalDao.getGoalById(goalId)?.syncId ?: return@withWriteLock 0L
            val sortOrder = goalActionDao.maxSortOrder(goalId) + 1
            val now = System.currentTimeMillis()
            val id = goalActionDao.insert(
                GoalActionEntity(
                    goalId = goalId,
                    title = trimmed,
                    completed = completed,
                    sortOrder = sortOrder,
                    occurredAt = occurredAt,
                    updatedAt = now,
                ),
            )
            goalActionDao.getById(id)?.let { syncQueueRecorder.recordGoalAction(it, goalSyncId) }
            id
        }

    override suspend fun setActionCompleted(actionId: Long, completed: Boolean) {
        SyncWriteGuard.withWriteLock {
            val existing = goalActionDao.getById(actionId) ?: return@withWriteLock
            val goalSyncId = savingsGoalDao.getGoalById(existing.goalId)?.syncId ?: return@withWriteLock
            val updated = existing.copy(completed = completed, updatedAt = System.currentTimeMillis())
            goalActionDao.update(updated)
            syncQueueRecorder.recordGoalAction(updated, goalSyncId)
        }
    }

    override suspend fun deleteAction(actionId: Long) {
        SyncWriteGuard.withWriteLock {
            val existing = goalActionDao.getById(actionId) ?: return@withWriteLock
            val goalSyncId = savingsGoalDao.getGoalById(existing.goalId)?.syncId
            goalActionDao.deleteById(actionId)
            if (goalSyncId != null) {
                syncQueueRecorder.recordGoalAction(existing, goalSyncId, deleted = true)
            }
        }
    }
}
