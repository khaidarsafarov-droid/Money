package com.example.money.data.trash

import com.example.money.data.local.dao.DebtorDao
import com.example.money.data.local.dao.SavingsGoalDao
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
        when (item.kind) {
            StagedDeleteKind.DEBT -> debtorRepository.restoreFromTrash(item.id)
            StagedDeleteKind.GOAL -> goalRepository.restoreFromTrash(item.id)
        }
    }

    suspend fun purge(item: TrashItem) {
        when (item.kind) {
            StagedDeleteKind.DEBT -> {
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
