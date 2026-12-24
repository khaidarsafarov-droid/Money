package com.example.money.data.trash

import com.example.money.data.local.dao.DebtorDao
import com.example.money.data.local.dao.SavingsGoalDao
import com.example.money.data.mapper.toDomain
import com.example.money.domain.repository.DebtorRepository
import com.example.money.domain.repository.GoalRepository
import com.example.money.settings.AppMode
import com.example.money.staged.StagedDeleteKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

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
    private val appMode: Flow<AppMode>,
) {
    fun observe(): Flow<List<TrashItem>> = combine(
        debtorDao.observeDeleted(),
        goalDao.observeDeleted(),
        appMode,
    ) { debts, goals, mode ->
        toItems(
            debts.filter { it.mode == mode.name },
            goals.filter { it.mode == mode.name },
        )
    }

    suspend fun items(): List<TrashItem> {
        val mode = appMode.first()
        return toItems(
            debtorDao.getDeleted().filter { it.mode == mode.name },
            goalDao.getDeleted().filter { it.mode == mode.name },
        )
    }

    private fun toItems(
        debts: List<com.example.money.data.local.entity.DebtorEntity>,
        goals: List<com.example.money.data.local.entity.SavingsGoalEntity>,
    ): List<TrashItem> {
        val debtItems = debts.map { entity ->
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
        val goalItems = goals.map { entity ->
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
        return (debtItems + goalItems).sortedByDescending { it.deletedAtUtc }
    }

    suspend fun restore(item: TrashItem) {
        when (item.kind) {
            StagedDeleteKind.DEBT -> debtorRepository.restoreFromTrash(item.id)
            StagedDeleteKind.GOAL -> goalRepository.restoreFromTrash(item.id)
        }
    }

    suspend fun purgeAll() {
        items().forEach { purge(it) }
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
        private const val DAY_MS: Long = 24L * 60L * 60L * 1000L

        /** Whole days left in the 30-day window, rounded up, never above 30. */
        fun daysRemaining(deletedAtUtc: Long, now: Long = System.currentTimeMillis()): Int {
            if (deletedAtUtc <= 0L) return 0
            val left = deletedAtUtc + RETENTION_MS - now
            if (left <= 0L) return 0
            return ((left + DAY_MS - 1) / DAY_MS).toInt().coerceAtMost(30)
        }
    }
}
