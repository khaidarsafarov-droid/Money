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
    private val database: AppDatabase,
    private val debtorDao: DebtorDao,
    private val debtPaymentDao: DebtPaymentDao,
    private val transferDao: TransferDao,
    private val expenseDao: ExpenseDao,
    private val syncQueueRecorder: SyncQueueRecorder,
    private val appMode: Flow<AppMode>,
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

    override suspend fun addDebtAdvance(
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

    override suspend fun updateDebtAdvance(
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

    override suspend fun deleteDebtAdvance(debtId: Long, advanceId: Long): Boolean =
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

    private suspend fun processDebtPaymentInternal(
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

    private suspend fun reversePaymentInternal(debtId: Long, paymentId: Long) {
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

    private suspend fun alignAdvances(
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

    private suspend fun tombstoneAdvance(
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

    override suspend fun resolveOverpayment(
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

    override suspend fun openCounterDebt(debtId: Long, extraCents: Long): Long? = SyncWriteGuard.withWriteLock {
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

    private suspend fun insertCounterDebt(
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

    private suspend fun appendDebtLedger(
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

    private suspend fun recordCreationOperation(debtor: com.example.money.domain.model.Debtor, at: Long) {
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

    private suspend fun syncCreationOperation(debtor: com.example.money.domain.model.Debtor, at: Long) {
        removeCreationOperations(debtor.id)
        recordCreationOperation(debtor, at)
    }

    private suspend fun removeCreationOperations(debtId: Long) {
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

    private suspend fun removeLinkedPaymentOperations(debtId: Long, paymentId: Long) {
        transferDao.getByDebtId(debtId).filter { it.debtPaymentId == paymentId }.forEach { transfer ->
            transferDao.delete(transfer)
            syncQueueRecorder.recordTransfer(transfer, deleted = true)
        }
        expenseDao.getByDebtId(debtId).filter { it.debtPaymentId == paymentId }.forEach { expense ->
            expenseDao.delete(expense)
            syncQueueRecorder.recordExpense(expense, deleted = true)
        }
    }

    private suspend fun updateLinkedPaymentOperations(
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

    private suspend fun removeAllLinkedOperations(debtId: Long) {
        transferDao.getByDebtId(debtId).forEach { transfer ->
            transferDao.delete(transfer)
            syncQueueRecorder.recordTransfer(transfer, deleted = true)
        }
        expenseDao.getByDebtId(debtId).forEach { expense ->
            expenseDao.delete(expense)
            syncQueueRecorder.recordExpense(expense, deleted = true)
        }
    }

    private suspend fun recordPaymentOperation(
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
}
