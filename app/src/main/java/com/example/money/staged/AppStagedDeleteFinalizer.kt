package com.example.money.staged

import com.example.money.calendar.DebtCalendarSyncService
import com.example.money.data.local.dao.SavingsGoalDao
import com.example.money.data.mapper.toDomain
import com.example.money.domain.repository.DebtorRepository
import com.example.money.domain.repository.GoalRepository
import com.example.money.notification.DebtReminderScheduler

/**
 * PR 1 still deletes the row when the undo window ends. Soft-delete and
 * trash recovery are added with the Room columns in the next migration.
 */
class AppStagedDeleteFinalizer(
    private val debtorRepository: DebtorRepository,
    private val goalRepository: GoalRepository,
    private val savingsGoalDao: SavingsGoalDao,
    private val debtCalendarSyncService: DebtCalendarSyncService,
    private val debtReminderScheduler: DebtReminderScheduler,
) {
    suspend fun finalize(record: StagedDeleteRecord) {
        when (record.kind) {
            StagedDeleteKind.DEBT -> finalizeDebt(record.id)
            StagedDeleteKind.GOAL -> finalizeGoal(record.id)
        }
    }

    suspend fun restoreHidden(record: StagedDeleteRecord) {
        when (record.kind) {
            StagedDeleteKind.DEBT -> {
                val debtor = debtorRepository.getDebtorById(record.id) ?: return
                debtorRepository.stageDelete(debtor)
            }
            StagedDeleteKind.GOAL -> {
                val goal = savingsGoalDao.getGoalById(record.id)?.toDomain() ?: return
                goalRepository.stageDelete(goal)
            }
        }
    }

    private suspend fun finalizeDebt(id: Long) {
        val debtor = debtorRepository.stagedDebtors().find { it.id == id }
            ?: debtorRepository.getDebtorById(id)
            ?: return
        debtCalendarSyncService.deleteDebtEvent(debtor.calendarEventId, debtor.id)
        debtorRepository.deleteDebtor(debtor)
        debtorRepository.unstageDelete(debtor.id)
        debtReminderScheduler.cancel(debtor.id)
    }

    private suspend fun finalizeGoal(id: Long) {
        val goal = goalRepository.stagedGoals().find { it.id == id }
            ?: savingsGoalDao.getGoalById(id)?.toDomain()
            ?: return
        goalRepository.deleteGoal(goal)
        goalRepository.unstageDelete(goal.id)
    }
}
