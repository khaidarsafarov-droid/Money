@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.money.data.repository

import androidx.room.withTransaction
import com.example.money.data.local.AppDatabase
import com.example.money.data.local.dao.DebtPaymentDao
import com.example.money.data.local.dao.DebtorDao
import com.example.money.data.local.dao.ExpenseDao
import com.example.money.data.local.dao.TransferDao
import com.example.money.data.local.entity.DebtAdvanceEntity
import com.example.money.data.local.entity.DebtPaymentEntity
import com.example.money.data.local.entity.SyncTombstoneEntity
import com.example.money.data.local.entity.SyncTombstoneRecordEntity
import com.example.money.data.local.entity.ExpenseEntity
import com.example.money.data.local.entity.TransferEntity
import com.example.money.data.mapper.toDomain
import com.example.money.data.mapper.toEntity
import com.example.money.data.sync.DebtAdvanceIds
import com.example.money.data.sync.FinanceSnapshotCodec
import com.example.money.data.sync.SyncQueueRecorder
import com.example.money.data.sync.SyncWriteGuard
import com.example.money.domain.sync.SyncEntityType
import com.example.money.domain.model.DebtStatus
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Expense
import com.example.money.domain.model.Transfer
import com.example.money.domain.repository.DebtorRepository
import com.example.money.domain.util.DebtDueDateUtils
import com.example.money.domain.util.DebtOperationLabels
import com.example.money.domain.util.HomeDebtStatusEngine
import com.example.money.domain.util.MoneyMath
import com.example.money.domain.util.StagedDeletes
import com.example.money.domain.model.DebtTab
import com.example.money.domain.model.DebtorFilter
import com.example.money.settings.AppMode
import com.example.money.domain.model.DebtorSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map


internal suspend fun DebtorRepositoryImpl.addDebtAdvanceInternal(
    debtId: Long,
    amountCents: Long,
    givenAt: Long,
    note: String,
    dateDue: Long?,
    phone: String?,
): Boolean = SyncWriteGuard.withWriteLock {
    if (amountCents <= 0L) return@withWriteLock false
    var applied = false
    val recordedAt = System.currentTimeMillis()
    database.withTransaction {
        val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
        database.debtAdvanceDao().insert(
            DebtAdvanceEntity(
                debtorId = debtId,
                amountCents = amountCents,
                currency = debtor.currency,
                givenAt = givenAt,
                note = note.trim(),
                mode = debtor.mode,
                updatedAt = recordedAt,
            ),
        )
        val newTarget = debtor.targetAmountCents + amountCents
        val nextDue = if (dateDue != null && dateDue > 0L && (debtor.dateDue <= 0L || dateDue < debtor.dateDue)) {
            dateDue
        } else {
            debtor.dateDue
        }
        val nextPhone = if (debtor.phone.isBlank() && !phone.isNullOrBlank()) phone.trim() else debtor.phone
        val updated = debtor.copy(
            targetAmountCents = newTarget,
            dateDue = nextDue,
            phone = nextPhone,
            status = MoneyMath.resolveDebtStatus(newTarget, debtor.currentAmountCents).name,
            logicalClock = debtor.logicalClock + 1,
            updatedAtUtc = recordedAt,
        )
        debtorDao.update(updated)
        appendDebtLedger(
            debtId = debtId,
            op = "ADJUSTMENT",
            delta = amountCents,
            currency = updated.currencyCode,
            at = recordedAt,
            clock = updated.logicalClock,
        )
        if (updated.affectsBalance) {
            recordCreationOperation(
                updated.toDomain().copy(
                    targetAmountCents = amountCents,
                    currentAmountCents = 0L,
                ),
                givenAt,
            )
        }
        applied = true
    }
    if (applied) {
        debtorDao.getDebtorById(debtId)?.let { syncQueueRecorder.recordDebt(it, recordedAt) }
    }
    applied
}


internal suspend fun DebtorRepositoryImpl.updateDebtAdvanceInternal(
    debtId: Long,
    advanceId: Long,
    amountCents: Long,
    givenAt: Long,
    note: String,
): Boolean = SyncWriteGuard.withWriteLock {
    if (amountCents <= 0L) return@withWriteLock false
    var applied = false
    val now = System.currentTimeMillis()
    database.withTransaction {
        val advance = database.debtAdvanceDao().getById(advanceId) ?: return@withTransaction
        if (advance.debtorId != debtId) return@withTransaction
        val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
        val newTarget = (debtor.targetAmountCents - advance.amountCents + amountCents).coerceAtLeast(0L)
        if (newTarget < debtor.currentAmountCents) return@withTransaction
        database.debtAdvanceDao().update(
            advance.copy(
                amountCents = amountCents,
                givenAt = givenAt,
                note = note.trim(),
                updatedAt = now,
            ),
        )
        val updated = debtor.copy(
            targetAmountCents = newTarget,
            status = MoneyMath.resolveDebtStatus(newTarget, debtor.currentAmountCents).name,
            logicalClock = debtor.logicalClock + 1,
            updatedAtUtc = now,
        )
        debtorDao.update(updated)
        appendDebtLedger(
            debtId = debtId,
            op = "ADJUSTMENT",
            delta = amountCents - advance.amountCents,
            currency = updated.currencyCode,
            at = now,
            clock = updated.logicalClock,
        )
        applied = true
    }
    if (applied) {
        debtorDao.getDebtorById(debtId)?.let { syncQueueRecorder.recordDebt(it, now) }
    }
    applied
}

internal suspend fun DebtorRepositoryImpl.deleteDebtAdvanceInternal(debtId: Long, advanceId: Long): Boolean =
    SyncWriteGuard.withWriteLock {
        var applied = false
        val now = System.currentTimeMillis()
        database.withTransaction {
            val advance = database.debtAdvanceDao().getById(advanceId) ?: return@withTransaction
            if (advance.debtorId != debtId) return@withTransaction
            val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
            val remainingAdvances = database.debtAdvanceDao().getForDebtor(debtId)
            if (remainingAdvances.size <= 1) return@withTransaction
            val newTarget = (debtor.targetAmountCents - advance.amountCents).coerceAtLeast(0L)
            if (newTarget < debtor.currentAmountCents) return@withTransaction
            database.debtAdvanceDao().deleteById(advanceId)
            tombstoneAdvance(advance, debtor.syncId, now)
            val updated = debtor.copy(
                targetAmountCents = newTarget,
                status = MoneyMath.resolveDebtStatus(newTarget, debtor.currentAmountCents).name,
                logicalClock = debtor.logicalClock + 1,
                updatedAtUtc = now,
            )
            debtorDao.update(updated)
            appendDebtLedger(
                debtId = debtId,
                op = "ADJUSTMENT",
                delta = -advance.amountCents,
                currency = updated.currencyCode,
                at = now,
                clock = updated.logicalClock,
            )
            applied = true
        }
        if (applied) {
            debtorDao.getDebtorById(debtId)?.let { syncQueueRecorder.recordDebt(it, now) }
        }
        applied
    }


internal suspend fun DebtorRepositoryImpl.alignAdvances(
    debtor: com.example.money.data.local.entity.DebtorEntity,
    at: Long,
) {
    val dao = database.debtAdvanceDao()
    val existing = dao.getForDebtor(debtor.id).toMutableList()
    existing.filter { it.mode != debtor.mode }.forEach { advance ->
        val updated = advance.copy(mode = debtor.mode, updatedAt = at)
        dao.update(updated)
        val index = existing.indexOfFirst { it.id == advance.id }
        if (index >= 0) existing[index] = updated
    }
    val sum = existing.sumOf { it.amountCents }
    val diff = debtor.targetAmountCents - sum
    if (diff == 0L) return
    if (existing.isEmpty()) {
        dao.insert(
            DebtAdvanceEntity(
                syncId = DebtAdvanceIds.opening(debtor.syncId),
                debtorId = debtor.id,
                amountCents = debtor.targetAmountCents,
                currency = debtor.currency,
                givenAt = debtor.dateGiven,
                note = "",
                mode = debtor.mode,
                updatedAt = at,
            ),
        )
        return
    }
    if (diff > 0L) {
        dao.insert(
            DebtAdvanceEntity(
                debtorId = debtor.id,
                amountCents = diff,
                currency = debtor.currency,
                givenAt = at,
                note = "",
                mode = debtor.mode,
                updatedAt = at,
            ),
        )
        return
    }
    var cut = -diff
    val ordered = existing.sortedWith(
        compareByDescending<DebtAdvanceEntity> { it.givenAt }.thenByDescending { it.id },
    )
    for (advance in ordered) {
        if (cut <= 0L) break
        val nextAmount = (advance.amountCents - cut).coerceAtLeast(0L)
        cut -= advance.amountCents - nextAmount
        if (nextAmount == 0L) {
            dao.deleteById(advance.id)
            tombstoneAdvance(advance, debtor.syncId, at)
        } else {
            dao.update(advance.copy(amountCents = nextAmount, updatedAt = at))
        }
    }
}

internal suspend fun DebtorRepositoryImpl.tombstoneAdvance(
    advance: DebtAdvanceEntity,
    debtorSyncId: String,
    at: Long,
) {
    val snapshot = FinanceSnapshotCodec.toSnapshotDebtAdvance(advance, debtorSyncId).copy(
        deleted = true,
        syncUpdatedAt = at,
    )
    database.syncTombstoneDao().upsert(
        SyncTombstoneEntity(
            entityType = SyncEntityType.DEBT_ADVANCE.name,
            entityId = advance.syncId,
            payloadJson = FinanceSnapshotCodec.encodeDebtAdvance(snapshot),
            syncUpdatedAt = at,
        ),
    )
}

internal suspend fun DebtorRepositoryImpl.resolveOverpaymentInternal(
    debtId: Long,
    enteredCents: Long,
    openCounter: Boolean,
): com.example.money.domain.model.OverpaymentResult = SyncWriteGuard.withWriteLock {
    var outcome: com.example.money.domain.model.OverpaymentResult =
        com.example.money.domain.model.OverpaymentResult.Rejected
    database.withTransaction {
        val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
        val remaining = MoneyMath.remainingCents(debtor.targetAmountCents, debtor.currentAmountCents)
        val plan = com.example.money.domain.util.OverpaymentPlanner.plan(remaining, enteredCents)
            ?: return@withTransaction
        if (processDebtPaymentInternal(debtId, plan.remainingMinor, false) == null) {
            return@withTransaction
        }
        if (!openCounter) {
            outcome = com.example.money.domain.model.OverpaymentResult.Settled
            return@withTransaction
        }
        val createdId = insertCounterDebt(debtor, plan.extraMinor)
        if (createdId == null) return@withTransaction
        outcome = com.example.money.domain.model.OverpaymentResult.CounterOpened(createdId)
    }
    (outcome as? com.example.money.domain.model.OverpaymentResult.CounterOpened)?.let { opened ->
        debtorDao.getDebtorById(opened.debtId)?.let { created ->
            syncQueueRecorder.recordDebt(created, maxOf(created.updatedAtUtc, System.currentTimeMillis()))
        }
    }
    outcome
}

internal suspend fun DebtorRepositoryImpl.openCounterDebtInternal(debtId: Long, extraCents: Long): Long? = SyncWriteGuard.withWriteLock {
    if (extraCents <= 0L) return@withWriteLock null
    var createdId: Long? = null
    database.withTransaction {
        val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
        val remaining = MoneyMath.remainingCents(debtor.targetAmountCents, debtor.currentAmountCents)
        if (remaining <= 0L) return@withTransaction
        if (processDebtPaymentInternal(debtId, remaining, false) == null && remaining > 0L) {
            return@withTransaction
        }
        createdId = insertCounterDebt(debtor, extraCents)
    }
    createdId?.let { id ->
        debtorDao.getDebtorById(id)?.let { created ->
            syncQueueRecorder.recordDebt(created, maxOf(created.updatedAtUtc, System.currentTimeMillis()))
        }
    }
    createdId
}

internal suspend fun DebtorRepositoryImpl.insertCounterDebt(
    debtor: com.example.money.data.local.entity.DebtorEntity,
    extraCents: Long,
): Long? {
    if (extraCents <= 0L) return null
    val now = System.currentTimeMillis()
    val opposite = if (debtor.debtType == DebtType.CREDITOR.name) {
        DebtType.DEBTOR.name
    } else {
        DebtType.CREDITOR.name
    }
    val newId = debtorDao.insert(
        debtor.copy(
            id = 0,
            syncId = com.example.money.data.sync.SyncIds.newId(),
            targetAmountCents = extraCents,
            currentAmountCents = 0,
            status = DebtStatus.ACTIVE.name,
            debtType = opposite,
            note = "Встречный долг",
            dateGiven = now,
            dateDue = now,
            logicalClock = 1,
            updatedAtUtc = now,
            isDeleted = false,
            deletedAtUtc = null,
            isStagedDelete = false,
            stagedUntilUtc = null,
        ),
    )
    appendDebtLedger(
        debtId = newId,
        op = "COUNTER_DEBT_OFFSET",
        delta = extraCents,
        currency = debtor.currencyCode.ifBlank { debtor.currency },
        at = now,
        clock = 1,
    )
    return newId
}

