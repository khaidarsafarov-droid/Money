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

class DebtorRepositoryImpl(
    internal val database: AppDatabase,
    internal val debtorDao: DebtorDao,
    internal val debtPaymentDao: DebtPaymentDao,
    internal val transferDao: TransferDao,
    internal val expenseDao: ExpenseDao,
    internal val syncQueueRecorder: SyncQueueRecorder,
    internal val appMode: Flow<AppMode>,
) : DebtorRepository {

    private val stagedDeletes = StagedDeletes<com.example.money.domain.model.Debtor>()

    private fun <T> scoped(query: (String) -> Flow<T>): Flow<T> =
        appMode.map { it.name }.distinctUntilChanged().flatMapLatest(query)

    override fun getAllDebtors(): Flow<List<com.example.money.domain.model.Debtor>> =
        stagedDeletes.excluding(
            scoped { mode -> debtorDao.getAllDebtorsWithPayments(mode) }
                .map { rows -> DebtorSort.sort(rows.map { it.toDomain() }) },
        ) { it.id }

    override fun getActiveDebtors(): Flow<List<com.example.money.domain.model.Debtor>> =
        stagedDeletes.excluding(
            scoped { mode -> debtorDao.getActiveDebtorsWithPayments(mode) }
                .map { rows -> DebtorSort.sort(rows.map { it.toDomain() }) },
        ) { it.id }

    override fun observeFilteredDebtors(
        tab: DebtTab,
        filter: DebtorFilter,
        searchQuery: String,
        now: Long,
    ): Flow<List<com.example.money.domain.model.Debtor>> {
        if (tab == DebtTab.Calendar) {
            return kotlinx.coroutines.flow.flowOf(emptyList())
        }
        val debtType = when (tab) {
            DebtTab.OwesMe -> DebtType.CREDITOR
            DebtTab.IOwe -> DebtType.DEBTOR
            DebtTab.Calendar -> DebtType.DEBTOR
        }
        val searchPattern = searchQuery.trim().let { query ->
            if (query.isBlank()) "%" else "%$query%"
        }
        return scoped { mode ->
            debtorDao.observeFilteredWithPayments(
            mode = mode,
            debtType = debtType.name,
            filter = filter.name,
            searchPattern = searchPattern,
            overdueBefore = DebtDueDateUtils.overdueBeforeMillis(now),
            soonBefore = DebtDueDateUtils.startPlusDays(now, HomeDebtStatusEngine.WEEK_DAYS),
        )
        }.map { rows ->
            DebtorSort.sort(rows.map { it.toDomain() }, now)
        }.let { flow -> stagedDeletes.excluding(flow) { it.id } }
    }

    override fun stageDelete(debtor: com.example.money.domain.model.Debtor) {
        stagedDeletes.stage(debtor.id, debtor)
    }

    override fun unstageDelete(id: Long) {
        stagedDeletes.unstage(id)
    }

    override fun hasStagedDeletes(): Boolean = !stagedDeletes.isEmpty()

    override fun stagedDebtors(): List<com.example.money.domain.model.Debtor> = stagedDeletes.snapshot()

    override suspend fun commitStagedDeletes() {
        stagedDeletes.snapshot().forEach { debtor ->
            deleteDebtor(debtor)
            stagedDeletes.unstage(debtor.id)
        }
    }

    override suspend fun addDebtor(debtor: com.example.money.domain.model.Debtor): Long =
        SyncWriteGuard.withWriteLock {
            val syncAt = System.currentTimeMillis()
            var newId = 0L
            database.withTransaction {
                val stamped = debtor.copy(mode = appMode.first())
                val entity = stamped.toEntity()
                newId = debtorDao.insert(entity)
                val stored = debtorDao.getDebtorById(newId) ?: return@withTransaction
                appendDebtLedger(
                    debtId = newId,
                    op = "INITIAL",
                    delta = stored.targetAmountCents,
                    currency = stored.currencyCode,
                    at = stored.dateGiven,
                    clock = stored.logicalClock,
                )
                database.debtAdvanceDao().insert(
                    DebtAdvanceEntity(
                        syncId = DebtAdvanceIds.opening(stored.syncId),
                        debtorId = newId,
                        amountCents = stored.targetAmountCents,
                        currency = stored.currency,
                        givenAt = stored.dateGiven,
                        note = "",
                        mode = stored.mode,
                        updatedAt = stored.dateGiven,
                    ),
                )
                if (stamped.affectsBalance) {
                    recordCreationOperation(stamped.copy(id = newId), syncAt)
                }
            }
            debtorDao.getDebtorById(newId)?.let { syncQueueRecorder.recordDebt(it, syncAt) }
            newId
        }

    override suspend fun updateDebtor(
        debtor: com.example.money.domain.model.Debtor,
        previousAffectsBalance: Boolean,
    ) {
        SyncWriteGuard.withWriteLock {
            val syncAt = System.currentTimeMillis()
            database.withTransaction {
                val existing = debtorDao.getDebtorById(debtor.id) ?: return@withTransaction
                val resolvedStatus = MoneyMath.resolveDebtStatus(
                    debtor.targetAmountCents,
                    debtor.currentAmountCents,
                )
                val updated = debtor.toEntity().copy(
                    syncId = existing.syncId,
                    status = resolvedStatus.name,
                    currencyCode = debtor.currency.ifBlank { existing.currencyCode },
                    isDeleted = existing.isDeleted,
                    deletedAtUtc = existing.deletedAtUtc,
                    isStagedDelete = existing.isStagedDelete,
                    stagedUntilUtc = existing.stagedUntilUtc,
                    logicalClock = existing.logicalClock + 1,
                    updatedAtUtc = syncAt,
                    originDeviceId = existing.originDeviceId,
                )
                debtorDao.update(updated)
                alignAdvances(updated, syncAt)

                if (previousAffectsBalance && !debtor.affectsBalance) {
                    removeAllLinkedOperations(debtor.id)
                } else if (!previousAffectsBalance && debtor.affectsBalance) {
                    recordCreationOperation(debtor.copy(id = debtor.id, status = resolvedStatus), syncAt)
                } else if (debtor.affectsBalance) {
                    syncCreationOperation(debtor, syncAt)
                }
            }
            debtorDao.getDebtorById(debtor.id)?.let { syncQueueRecorder.recordDebt(it, syncAt) }
        }
    }

    override suspend fun getDebtorById(id: Long): com.example.money.domain.model.Debtor? {
        val entity = debtorDao.getDebtorById(id) ?: return null
        val payments = debtPaymentDao.getPaymentsForDebtor(entity.mode, id)
        val advances = database.debtAdvanceDao().getForDebtor(id)
        return entity.toDomain(payments, advances)
    }

    override suspend fun addDebtAdvance(debtId: Long, amountCents: Long, givenAt: Long, note: String, dateDue: Long?, phone: String?): Boolean = addDebtAdvanceInternal(debtId, amountCents, givenAt, note, dateDue, phone)

    override suspend fun markAsPaid(id: Long, affectsBalance: Boolean) {
        SyncWriteGuard.withWriteLock {
            val debtor = debtorDao.getDebtorById(id) ?: return@withWriteLock
            val remaining = MoneyMath.remainingCents(debtor.targetAmountCents, debtor.currentAmountCents)
            if (remaining > 0L) {
                processDebtPaymentInternal(id, remaining, affectsBalance)
            }
        }
    }

    override suspend fun processDebtPayment(
        debtId: Long,
        paymentCents: Long,
        affectsBalance: Boolean,
        paidAt: Long,
    ): Boolean = recordDebtPayment(debtId, paymentCents, affectsBalance, paidAt) != null

    override suspend fun recordDebtPayment(
        debtId: Long,
        paymentCents: Long,
        affectsBalance: Boolean,
        paidAt: Long,
    ): Long? = SyncWriteGuard.withWriteLock {
        processDebtPaymentInternal(debtId, paymentCents, affectsBalance, paidAt)
    }

    override suspend fun undoDebtPayment(debtId: Long, paymentId: Long) {
        SyncWriteGuard.withWriteLock {
            reversePaymentInternal(debtId, paymentId)
            removeLinkedPaymentOperations(debtId, paymentId)
        }
    }

    override suspend fun updateDebtPayment(
        debtId: Long,
        paymentId: Long,
        amountCents: Long,
        paidAt: Long,
    ): Boolean = SyncWriteGuard.withWriteLock {
        if (amountCents <= 0L) return@withWriteLock false
        var applied = false
        val now = System.currentTimeMillis()
        database.withTransaction {
            val payment = debtPaymentDao.getById(paymentId) ?: return@withTransaction
            if (payment.debtorId != debtId) return@withTransaction
            val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
            val remainingWithout = MoneyMath.remainingCents(
                debtor.targetAmountCents,
                (debtor.currentAmountCents - payment.amountCents).coerceAtLeast(0L),
            )
            if (amountCents > remainingWithout) return@withTransaction
            val newCurrent = (debtor.currentAmountCents - payment.amountCents + amountCents).coerceAtLeast(0L)
            val updatedPayment = payment.copy(amountCents = amountCents, paidAt = paidAt)
            debtPaymentDao.update(updatedPayment)
            val updatedDebtor = debtor.copy(
                currentAmountCents = newCurrent,
                status = com.example.money.domain.model.storedDebtStatus(
                    debtor.targetAmountCents,
                    newCurrent,
                ).name,
                logicalClock = debtor.logicalClock + 1,
                updatedAtUtc = now,
            )
            debtorDao.update(updatedDebtor)
            appendDebtLedger(
                debtId = debtId,
                op = "PAYMENT_EDIT",
                delta = payment.amountCents - amountCents,
                currency = updatedDebtor.currencyCode,
                at = now,
                clock = updatedDebtor.logicalClock,
            )
            updateLinkedPaymentOperations(debtId, paymentId, amountCents, paidAt)
            applied = true
        }
        if (applied) {
            debtPaymentDao.getById(paymentId)?.let { payment ->
                syncQueueRecorder.recordDebtPayment(payment, syncUpdatedAt = now)
            }
            debtorDao.getDebtorById(debtId)?.let { debtor ->
                syncQueueRecorder.recordDebt(debtor, now)
            }
        }
        applied
    }

    override suspend fun updateDebtAdvance(debtId: Long, advanceId: Long, amountCents: Long, givenAt: Long, note: String): Boolean = updateDebtAdvanceInternal(debtId, advanceId, amountCents, givenAt, note)

    override suspend fun deleteDebtAdvance(debtId: Long, advanceId: Long): Boolean =
        deleteDebtAdvanceInternal(debtId, advanceId)

    internal suspend fun processDebtPaymentInternal(
        debtId: Long,
        paymentCents: Long,
        affectsBalance: Boolean,
        paidAt: Long = System.currentTimeMillis(),
    ): Long? {
        if (paymentCents <= 0L) return null

        var applied = false
        var paymentId: Long? = null
        database.withTransaction {
            val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
            if (debtor.status == DebtStatus.COMPLETED.name ||
                debtor.status == DebtStatus.SETTLED.name ||
                debtor.status == DebtStatus.ARCHIVED.name
            ) {
                return@withTransaction
            }

            val remaining = MoneyMath.remainingCents(debtor.targetAmountCents, debtor.currentAmountCents)
            val cappedPayment = minOf(paymentCents, remaining)
            if (cappedPayment <= 0L) return@withTransaction

            val newCurrent = debtor.currentAmountCents + cappedPayment
            val newStatus = com.example.money.domain.model.storedDebtStatus(
                debtor.targetAmountCents,
                newCurrent,
            )
            val recordedAt = System.currentTimeMillis()

            val insertedPaymentId = debtPaymentDao.insert(
                DebtPaymentEntity(
                    debtorId = debtId,
                    amountCents = cappedPayment,
                    currency = debtor.currency,
                    paidAt = paidAt,
                    affectsBalance = affectsBalance,
                    mode = debtor.mode,
                ),
            )
            paymentId = insertedPaymentId

            val updatedDebtor = debtor.copy(
                currentAmountCents = newCurrent,
                status = newStatus.name,
                logicalClock = debtor.logicalClock + 1,
                updatedAtUtc = recordedAt,
            )
            debtorDao.update(updatedDebtor)
            appendDebtLedger(
                debtId = debtId,
                op = "PAYMENT",
                delta = -cappedPayment,
                currency = updatedDebtor.currencyCode,
                at = paidAt,
                clock = updatedDebtor.logicalClock,
            )

            if (affectsBalance) {
                recordPaymentOperation(
                    debtor = updatedDebtor,
                    paymentCents = cappedPayment,
                    paymentId = insertedPaymentId,
                    paidAt = paidAt,
                )
            }
            applied = true
        }

        if (applied) {
            val recordedAt = System.currentTimeMillis()
            paymentId?.let { id ->
                debtPaymentDao.getById(id)?.let { payment ->
                    syncQueueRecorder.recordDebtPayment(
                        payment,
                        syncUpdatedAt = maxOf(payment.paidAt, recordedAt),
                    )
                }
            }
            debtorDao.getDebtorById(debtId)?.let { debtor ->
                val latestPaidAt = debtPaymentDao.getPaymentsForDebtor(debtor.mode, debtId)
                    .maxOfOrNull { it.paidAt } ?: recordedAt
                syncQueueRecorder.recordDebt(debtor, maxOf(latestPaidAt, recordedAt))
            }
        }
        return if (applied) paymentId else null
    }

    override suspend fun deleteDebtor(debtor: com.example.money.domain.model.Debtor) {
        SyncWriteGuard.withWriteLock {
            deleteDebtorLocked(debtor.id)
        }
    }

    override suspend fun restoreFromTrash(id: Long) {
        SyncWriteGuard.withWriteLock {
            database.withTransaction {
                val now = System.currentTimeMillis()
                debtorDao.restore(id, now)
                val restored = debtorDao.getDebtorById(id) ?: return@withTransaction
                syncQueueRecorder.recordDebt(restored, maxOf(restored.updatedAtUtc, now))
            }
        }
    }

    private suspend fun deleteDebtorLocked(id: Long) {
        val syncAt = System.currentTimeMillis()
        val existing = debtorDao.getDebtorById(id) ?: return
        val deletedPayments = debtPaymentDao.getPaymentsForDebtor(existing.mode, id)
        val tombstoneClock = existing.logicalClock + 1
        database.withTransaction {
            database.ledgerDao().upsertTombstone(
                SyncTombstoneRecordEntity(
                    entityType = "DEBT",
                    entityId = existing.syncId,
                    deletedAtUtc = syncAt,
                    logicalClock = tombstoneClock,
                    originDeviceId = existing.originDeviceId,
                ),
            )
            removeAllLinkedOperations(id)
            debtorDao.delete(existing)
            deletedPayments.forEach { payment ->
                syncQueueRecorder.recordDebtPayment(
                    entity = payment,
                    deleted = true,
                    debtorSyncId = existing.syncId,
                    syncUpdatedAt = syncAt,
                )
            }
            syncQueueRecorder.recordDebt(
                existing.copy(logicalClock = tombstoneClock, isDeleted = true, updatedAtUtc = syncAt),
                syncAt,
                deleted = true,
            )
        }
    }

    override suspend fun handleTransferDeleted(transfer: Transfer) {
        SyncWriteGuard.withWriteLock {
            val debtId = transfer.debtId ?: return@withWriteLock
            if (transfer.debtPaymentId != null) {
                reversePaymentInternal(debtId, transfer.debtPaymentId)
            } else {
                val debtor = debtorDao.getDebtorById(debtId) ?: return@withWriteLock
                if (debtor.affectsBalance) {
                    debtorDao.update(debtor.copy(affectsBalance = false))
                    syncQueueRecorder.recordDebt(debtor.copy(affectsBalance = false), System.currentTimeMillis())
                }
            }
        }
    }

    override suspend fun handleExpenseDeleted(expense: Expense) {
        SyncWriteGuard.withWriteLock {
            val debtId = expense.debtId ?: return@withWriteLock
            if (expense.debtPaymentId != null) {
                reversePaymentInternal(debtId, expense.debtPaymentId)
            } else {
                val debtor = debtorDao.getDebtorById(debtId) ?: return@withWriteLock
                if (debtor.affectsBalance) {
                    debtorDao.update(debtor.copy(affectsBalance = false))
                    syncQueueRecorder.recordDebt(debtor.copy(affectsBalance = false), System.currentTimeMillis())
                }
            }
        }
    }

    internal suspend fun reversePaymentInternal(debtId: Long, paymentId: Long) {
        val deletedPayment = debtPaymentDao.getById(paymentId)
        val now = System.currentTimeMillis()
        database.withTransaction {
            val payment = deletedPayment ?: return@withTransaction
            val debtor = debtorDao.getDebtorById(debtId) ?: return@withTransaction
            val newCurrent = (debtor.currentAmountCents - payment.amountCents).coerceAtLeast(0L)
            val updated = debtor.copy(
                currentAmountCents = newCurrent,
                status = com.example.money.domain.model.storedDebtStatus(
                    debtor.targetAmountCents,
                    newCurrent,
                ).name,
                logicalClock = debtor.logicalClock + 1,
                updatedAtUtc = now,
            )
            debtorDao.update(updated)
            debtPaymentDao.deleteById(paymentId)
            appendDebtLedger(
                debtId = debtId,
                op = "PAYMENT_REVERSAL",
                delta = payment.amountCents,
                currency = updated.currencyCode,
                at = now,
                clock = updated.logicalClock,
            )
        }
        deletedPayment?.let { syncQueueRecorder.recordDebtPayment(it, deleted = true) }
        debtorDao.getDebtorById(debtId)?.let { syncQueueRecorder.recordDebt(it, now) }
    }

    override suspend fun resolveOverpayment(debtId: Long, enteredCents: Long, openCounter: Boolean) = resolveOverpaymentInternal(debtId, enteredCents, openCounter)

    override suspend fun openCounterDebt(debtId: Long, extraCents: Long): Long? =
        openCounterDebtInternal(debtId, extraCents)
}
