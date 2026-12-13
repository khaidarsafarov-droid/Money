package com.example.money.staged

import com.example.money.calendar.DebtCalendarSyncService
import com.example.money.data.local.dao.LedgerDao
import com.example.money.data.local.dao.SavingsGoalDao
import com.example.money.data.local.entity.SyncTombstoneRecordEntity
import com.example.money.data.mapper.toDomain
import com.example.money.domain.repository.DebtorRepository
import com.example.money.domain.repository.GoalRepository
import com.example.money.notification.DebtReminderScheduler

/**
 * Persists the undo window and, when it ends, soft-deletes the row.
 * A tombstone is written only by [purge], after the trash window or an explicit permanent delete.
 */
class AppStagedDeleteFinalizer(
    private val debtorRepository: DebtorRepository,
    private val goalRepository: GoalRepository,
    private val savingsGoalDao: SavingsGoalDao,
    private val ledgerDao: LedgerDao,
    private val debtCalendarSyncService: DebtCalendarSyncService,
    private val debtReminderScheduler: DebtReminderScheduler,
    private val debtorDao: com.example.money.data.local.dao.DebtorDao,
) {
    suspend fun onStaged(record: StagedDeleteRecord) {
        val now = System.currentTimeMillis()
        when (record.kind) {
            StagedDeleteKind.DEBT -> debtorDao.markStaged(record.id, record.stagedUntilUtc, now)
            StagedDeleteKind.GOAL -> savingsGoalDao.markStaged(record.id, record.stagedUntilUtc, now)
        }
    }

    suspend fun onUndone(record: StagedDeleteRecord) {
        when (record.kind) {
            StagedDeleteKind.DEBT -> debtorDao.clearStaged(record.id)
            StagedDeleteKind.GOAL -> savingsGoalDao.clearStaged(record.id)
        }
    }

    suspend fun finalize(record: StagedDeleteRecord) {
        when (record.kind) {
            StagedDeleteKind.DEBT -> finalizeDebt(record.id)
            StagedDeleteKind.GOAL -> finalizeGoal(record.id)
        }
    }

    suspend fun restoreHidden(record: StagedDeleteRecord) {
        onStaged(record)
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

    suspend fun purge(kind: StagedDeleteKind, id: Long, syncId: String, logicalClock: Long, originDeviceId: String) {
        val now = System.currentTimeMillis()
        ledgerDao.upsertTombstone(
            SyncTombstoneRecordEntity(
                entityType = kind.name,
                entityId = syncId,
                deletedAtUtc = now,
                logicalClock = logicalClock,
                originDeviceId = originDeviceId,
            ),
        )
        when (kind) {
            StagedDeleteKind.DEBT -> {
                ledgerDao.deleteDebtEntries(id)
                val debtor = debtorRepository.getDebtorById(id) ?: return
                debtorRepository.deleteDebtor(debtor)
            }
            StagedDeleteKind.GOAL -> {
                val goal = savingsGoalDao.getGoalById(id)?.toDomain() ?: return
                goalRepository.deleteGoal(goal)
            }
        }
    }

    private suspend fun finalizeDebt(id: Long) {
        val debtor = debtorRepository.stagedDebtors().find { it.id == id }
            ?: debtorRepository.getDebtorById(id)
        if (debtor != null) {
            debtCalendarSyncService.deleteDebtEvent(debtor.calendarEventId, debtor.id)
            debtReminderScheduler.cancel(debtor.id)
            debtorRepository.unstageDelete(debtor.id)
        }
        debtorDao.softDelete(id, System.currentTimeMillis())
    }

    private suspend fun finalizeGoal(id: Long) {
        goalRepository.unstageDelete(id)
        savingsGoalDao.softDelete(id, System.currentTimeMillis())
    }
}
