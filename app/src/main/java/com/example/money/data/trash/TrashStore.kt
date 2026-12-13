package com.example.money.data.trash

import com.example.money.data.local.dao.DebtorDao
import com.example.money.data.local.dao.LedgerDao
import com.example.money.data.local.dao.SavingsGoalDao
import com.example.money.data.local.entity.SyncTombstoneRecordEntity
import com.example.money.data.mapper.toDomain
import com.example.money.domain.repository.DebtorRepository
import com.example.money.domain.repository.GoalRepository
import com.example.money.staged.StagedDeleteKind

data class TrashItem(
    val kind: StagedDeleteKind,
    val id: Long,
    val title: String,
    val deletedAtUtc: Long,
    val syncId: String,
    val logicalClock: Long,
    val originDeviceId: String,
)

class TrashStore(
    private val debtorDao: DebtorDao,
    private val goalDao: SavingsGoalDao,
    private val ledgerDao: LedgerDao,
    private val debtorRepository: DebtorRepository,
    private val goalRepository: GoalRepository,
) {
    suspend fun items(): List<TrashItem> {
        val debts = debtorDao.getDeleted().map { entity ->
            TrashItem(
                kind = StagedDeleteKind.DEBT,
                id = entity.id,
                title = entity.name,
                deletedAtUtc = entity.deletedAtUtc ?: 0L,
                syncId = entity.syncId,
                logicalClock = entity.logicalClock,
                originDeviceId = entity.originDeviceId,
            )
        }
        val goals = goalDao.getDeleted().map { entity ->
            TrashItem(
                kind = StagedDeleteKind.GOAL,
                id = entity.id,
                title = entity.name,
                deletedAtUtc = entity.deletedAtUtc ?: 0L,
                syncId = entity.syncId,
                logicalClock = entity.logicalClock,
                originDeviceId = entity.originDeviceId,
            )
        }
        return (debts + goals).sortedByDescending { it.deletedAtUtc }
    }

    suspend fun restore(item: TrashItem) {
        val now = System.currentTimeMillis()
        when (item.kind) {
            StagedDeleteKind.DEBT -> debtorDao.restore(item.id, now)
            StagedDeleteKind.GOAL -> goalDao.restore(item.id, now)
        }
    }

    suspend fun purge(item: TrashItem) {
        val now = System.currentTimeMillis()
        ledgerDao.upsertTombstone(
            SyncTombstoneRecordEntity(
                entityType = item.kind.name,
                entityId = item.syncId,
                deletedAtUtc = now,
                logicalClock = item.logicalClock,
                originDeviceId = item.originDeviceId,
            ),
        )
        when (item.kind) {
            StagedDeleteKind.DEBT -> {
                ledgerDao.deleteDebtEntries(item.id)
                debtorRepository.getDebtorById(item.id)?.let { debtorRepository.deleteDebtor(it) }
            }
            StagedDeleteKind.GOAL -> {
                goalDao.getGoalById(item.id)?.toDomain()?.let { goalRepository.deleteGoal(it) }
            }
        }
    }

    suspend fun purgeExpired(now: Long = System.currentTimeMillis()) {
        val cutoff = now - RETENTION_MS
        debtorDao.expired(cutoff).forEach { entity ->
            purge(
                TrashItem(
                    kind = StagedDeleteKind.DEBT,
                    id = entity.id,
                    title = entity.name,
                    deletedAtUtc = entity.deletedAtUtc ?: 0L,
                    syncId = entity.syncId,
                    logicalClock = entity.logicalClock,
                    originDeviceId = entity.originDeviceId,
                ),
            )
        }
        goalDao.expired(cutoff).forEach { entity ->
            purge(
                TrashItem(
                    kind = StagedDeleteKind.GOAL,
                    id = entity.id,
                    title = entity.name,
                    deletedAtUtc = entity.deletedAtUtc ?: 0L,
                    syncId = entity.syncId,
                    logicalClock = entity.logicalClock,
                    originDeviceId = entity.originDeviceId,
                ),
            )
        }
    }

    companion object {
        const val RETENTION_MS: Long = 30L * 24L * 60L * 60L * 1000L
    }
}
