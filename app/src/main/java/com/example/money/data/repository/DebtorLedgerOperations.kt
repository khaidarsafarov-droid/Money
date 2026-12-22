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


internal suspend fun DebtorRepositoryImpl.appendDebtLedger(
    debtId: Long,
    op: String,
    delta: Long,
    currency: String,
    at: Long,
    clock: Long,
) {
    if (delta == 0L) return
    val seq = database.ledgerDao().nextDebtSeq(debtId) + 1
    database.ledgerDao().insertDebtEntry(
        com.example.money.data.local.entity.DebtLedgerEntryEntity(
            id = java.util.UUID.randomUUID().toString(),
            debtId = debtId,
            op = op,
            deltaMinor = delta,
            currencyCode = currency.ifBlank { "USD" },
            createdAtUtc = at,
            clientSeq = seq,
            logicalClock = clock.coerceAtLeast(1L),
        ),
    )
}

internal suspend fun DebtorRepositoryImpl.recordCreationOperation(debtor: com.example.money.domain.model.Debtor, at: Long) {
    val bookedCents = if (debtor.currentAmountCents > 0L) {
        debtor.remainingAmountCents
    } else {
        debtor.targetAmountCents
    }
    if (bookedCents <= 0L) return
    val amountCents = bookedCents
    when (debtor.debtType) {
        DebtType.CREDITOR -> {
            val id = expenseDao.insert(
                ExpenseEntity(
                    amountCents = amountCents,
                    category = DebtOperationLabels.categoryDebt,
                    date = at,
                    note = DebtOperationLabels.creationNote(debtor.name),
                    isConfirmed = true,
                    debtId = debtor.id,
                    mode = debtor.mode.name,
                ),
            )
            expenseDao.getById(id)?.let { syncQueueRecorder.recordExpense(it) }
        }
        DebtType.DEBTOR -> {
            val id = transferDao.insert(
                TransferEntity(
                    amountCents = amountCents,
                    date = at,
                    isConfirmed = true,
                    goalId = null,
                    debtId = debtor.id,
                    note = DebtOperationLabels.creationNote(debtor.name),
                    mode = debtor.mode.name,
                ),
            )
            transferDao.getById(id)?.let { syncQueueRecorder.recordTransfer(it) }
        }
    }
}

internal suspend fun DebtorRepositoryImpl.syncCreationOperation(debtor: com.example.money.domain.model.Debtor, at: Long) {
    removeCreationOperations(debtor.id)
    recordCreationOperation(debtor, at)
}

internal suspend fun DebtorRepositoryImpl.removeCreationOperations(debtId: Long) {
    transferDao.getByDebtId(debtId)
        .filter { it.debtPaymentId == null }
        .forEach { transfer ->
            transferDao.delete(transfer)
            syncQueueRecorder.recordTransfer(transfer, deleted = true)
        }
    expenseDao.getByDebtId(debtId)
        .filter { it.debtPaymentId == null }
        .forEach { expense ->
            expenseDao.delete(expense)
            syncQueueRecorder.recordExpense(expense, deleted = true)
        }
}

internal suspend fun DebtorRepositoryImpl.removeLinkedPaymentOperations(debtId: Long, paymentId: Long) {
    transferDao.getByDebtId(debtId).filter { it.debtPaymentId == paymentId }.forEach { transfer ->
        transferDao.delete(transfer)
        syncQueueRecorder.recordTransfer(transfer, deleted = true)
    }
    expenseDao.getByDebtId(debtId).filter { it.debtPaymentId == paymentId }.forEach { expense ->
        expenseDao.delete(expense)
        syncQueueRecorder.recordExpense(expense, deleted = true)
    }
}

internal suspend fun DebtorRepositoryImpl.updateLinkedPaymentOperations(
    debtId: Long,
    paymentId: Long,
    amountCents: Long,
    paidAt: Long,
) {
    transferDao.getByDebtId(debtId).filter { it.debtPaymentId == paymentId }.forEach { transfer ->
        val updated = transfer.copy(amountCents = amountCents, date = paidAt)
        transferDao.upsert(updated)
        syncQueueRecorder.recordTransfer(updated)
    }
    expenseDao.getByDebtId(debtId).filter { it.debtPaymentId == paymentId }.forEach { expense ->
        val updated = expense.copy(amountCents = amountCents, date = paidAt)
        expenseDao.upsert(updated)
        syncQueueRecorder.recordExpense(updated)
    }
}

internal suspend fun DebtorRepositoryImpl.removeAllLinkedOperations(debtId: Long) {
    transferDao.getByDebtId(debtId).forEach { transfer ->
        transferDao.delete(transfer)
        syncQueueRecorder.recordTransfer(transfer, deleted = true)
    }
    expenseDao.getByDebtId(debtId).forEach { expense ->
        expenseDao.delete(expense)
        syncQueueRecorder.recordExpense(expense, deleted = true)
    }
}

internal suspend fun DebtorRepositoryImpl.recordPaymentOperation(
    debtor: com.example.money.data.local.entity.DebtorEntity,
    paymentCents: Long,
    paymentId: Long,
    paidAt: Long,
) {
    val amountCents = paymentCents
    when (runCatching { DebtType.valueOf(debtor.debtType) }.getOrDefault(DebtType.CREDITOR)) {
        DebtType.CREDITOR -> {
            val id = transferDao.insert(
                TransferEntity(
                    amountCents = amountCents,
                    date = paidAt,
                    isConfirmed = true,
                    goalId = null,
                    debtId = debtor.id,
                    debtPaymentId = paymentId,
                    note = DebtOperationLabels.returnNote(debtor.name),
                    mode = debtor.mode,
                ),
            )
            transferDao.getById(id)?.let { syncQueueRecorder.recordTransfer(it) }
        }
        DebtType.DEBTOR -> {
            val id = expenseDao.insert(
                ExpenseEntity(
                    amountCents = amountCents,
                    category = DebtOperationLabels.categoryDebt,
                    date = paidAt,
                    note = DebtOperationLabels.paymentNote(debtor.name),
                    isConfirmed = true,
                    debtId = debtor.id,
                    debtPaymentId = paymentId,
                    mode = debtor.mode,
                ),
            )
            expenseDao.getById(id)?.let { syncQueueRecorder.recordExpense(it) }
        }
    }
}
