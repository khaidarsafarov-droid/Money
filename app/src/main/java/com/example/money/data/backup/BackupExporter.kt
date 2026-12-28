package com.example.money.data.backup

import com.example.money.data.datastore.PortablePreferencesStorage
import com.example.money.data.local.AppDatabase
import com.example.money.data.sync.SyncWriteGuard
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupClient
import com.example.money.domain.backup.BackupDebtAdvance
import com.example.money.domain.backup.BackupDebtPayment
import com.example.money.domain.backup.BackupDebtor
import com.example.money.domain.backup.BackupExpense
import com.example.money.domain.backup.BackupGoal
import com.example.money.domain.backup.BackupGoalAction
import com.example.money.domain.backup.BackupLuckDiaryEntry
import com.example.money.domain.backup.BackupManifest
import com.example.money.domain.backup.BackupNote
import com.example.money.domain.backup.BackupNoteLine
import com.example.money.domain.backup.BackupRecordCounts
import com.example.money.domain.backup.BackupTransfer
import com.example.money.domain.backup.BackupValidationException
import com.example.money.domain.util.MoneyMath

class BackupExporter(
    private val database: AppDatabase,
    private val preferencesStore: PortablePreferencesStorage,
    private val visionImageStorage: VisionImageStorage,
    private val appVersionName: String,
    private val codec: BackupBundleCodec = BackupBundleCodec(),
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) {

    suspend fun exportBundle(): BackupBundle =
        SyncWriteGuard.withWriteLock { exportBundleLocked() }

    internal suspend fun exportBundleLocked(): BackupBundle {
        val allGoals = database.savingsGoalDao().getAllGoalsOnce()
        val allDebtors = database.debtorDao().getAllDebtorsOnce()
        val allDebtPayments = database.debtPaymentDao().getAllPaymentsOnce()
        val allDebtAdvances = database.debtAdvanceDao().getAllOnce()
        val transfers = database.transferDao().getAllOnce()
        val expenses = database.expenseDao().getAllOnce()
        val luckEntries = database.luckDiaryDao().getAllOnce()
        val allGoalActions = database.goalActionDao().getAllOnce()
        val allNotes = database.financeNoteDao().getAllNotesOnce()
        val allNoteLines = database.financeNoteDao().getAllLinesOnce()
        val clients = database.clientDao().getAllOnce()

        // Exclude soft-deleted (trashed) records so deleted items never resurrect as active on restore.
        val trashedGoalIds = allGoals.filter { it.isDeleted }.mapTo(mutableSetOf()) { it.id }
        val trashedDebtorIds = allDebtors.filter { it.isDeleted }.mapTo(mutableSetOf()) { it.id }
        val trashedNoteIds = allNotes.filter { it.deletedAt != null }.mapTo(mutableSetOf()) { it.id }
        val trashedPaymentIds = allDebtPayments
            .filter { it.debtorId in trashedDebtorIds }
            .mapTo(mutableSetOf()) { it.id }

        val goals = allGoals.filter { !it.isDeleted }
        val debtors = allDebtors.filter { !it.isDeleted }
        val notes = allNotes.filter { it.deletedAt == null }
        val goalActions = allGoalActions.filter { it.goalId !in trashedGoalIds }
        val noteLines = allNoteLines.filter { it.noteId !in trashedNoteIds }
        val debtAdvances = allDebtAdvances.filter { it.debtorId !in trashedDebtorIds }
        val debtPayments = allDebtPayments.filter { it.debtorId !in trashedDebtorIds }

        val clientSyncIds = clients.associate { it.id to it.syncId }
        val goalSyncIds = goals.associate { it.id to it.syncId }
        val noteSyncIds = notes.associate { it.id to it.syncId }
        val debtorSyncIds = debtors.associate { it.id to it.syncId }
        val paymentSyncIds = debtPayments.associate { it.id to it.syncId }

        return codec.canonicalize(
            BackupBundle(
                manifest = BackupManifest(
                    formatVersion = BackupBundle.CURRENT_FORMAT_VERSION,
                    createdAtEpochMillis = currentTimeMillis(),
                    appVersionName = appVersionName,
                    recordCounts = BackupRecordCounts.EMPTY,
                    contentSha256 = "",
                ),
                goals = goals.map { goal ->
                    BackupGoal(
                        syncId = goal.syncId,
                        name = goal.name,
                        targetAmountCents = goal.targetAmountCents,
                        currentAmountCents = goal.currentAmountCents,
                        currency = goal.currency,
                        updatedAtEpochMillis = goal.updatedAt,
                        deadlineEpochMillis = goal.deadlineMillis,
                        kind = goal.kind,
                        mode = goal.mode,
                        logicalClock = goal.logicalClock,
                        originDeviceId = goal.originDeviceId,
                    )
                },
                goalActions = goalActions.map { action ->
                    BackupGoalAction(
                        syncId = action.syncId,
                        goalSyncId = goalSyncIds.requireReference(
                            action.goalId,
                            "Goal action ${action.syncId}",
                            "goal",
                        ),
                        title = action.title,
                        completed = action.completed,
                        sortOrder = action.sortOrder,
                        occurredAtEpochMillis = action.occurredAt,
                        updatedAtEpochMillis = action.updatedAt,
                    )
                },
                notes = notes.map { note ->
                    BackupNote(
                        syncId = note.syncId,
                        title = note.title,
                        kind = note.kind,
                        body = note.body,
                        mark = note.mark,
                        closed = note.closed,
                        createdAtEpochMillis = note.createdAt,
                        updatedAtEpochMillis = note.updatedAt,
                        mode = note.mode,
                        pinned = note.pinned,
                    )
                },
                noteLines = noteLines.map { line ->
                    BackupNoteLine(
                        syncId = line.syncId,
                        noteSyncId = noteSyncIds.requireReference(
                            line.noteId,
                            "Note line ${line.syncId}",
                            "note",
                        ),
                        label = line.label,
                        amountCents = line.amountCents,
                        sortOrder = line.sortOrder,
                        occurredAtEpochMillis = line.occurredAt,
                        updatedAtEpochMillis = line.updatedAt,
                    )
                },
                debtors = debtors.map { debtor ->
                    BackupDebtor(
                        syncId = debtor.syncId,
                        name = debtor.name,
                        targetAmountCents = debtor.targetAmountCents,
                        currentAmountCents = debtor.currentAmountCents,
                        currency = debtor.currency,
                        status = debtor.status,
                        debtType = debtor.debtType,
                        affectsBalance = debtor.affectsBalance,
                        note = debtor.note,
                        dateGivenEpochMillis = debtor.dateGiven,
                        dateDueEpochMillis = debtor.dateDue,
                        loanCategory = debtor.loanCategory,
                        interestRateBps = debtor.interestRateBps,
                        phone = debtor.phone,
                        email = debtor.email,
                        mode = debtor.mode,
                        clientSyncId = debtor.clientId?.let { clientSyncIds[it] },
                        logicalClock = debtor.logicalClock,
                        originDeviceId = debtor.originDeviceId,
                    )
                },
                debtAdvances = debtAdvances.map { advance ->
                    BackupDebtAdvance(
                        syncId = advance.syncId,
                        debtorSyncId = debtorSyncIds.requireReference(
                            advance.debtorId,
                            "Debt advance ${advance.syncId}",
                            "debtor",
                        ),
                        amountCents = advance.amountCents,
                        currency = advance.currency,
                        givenAtEpochMillis = advance.givenAt,
                        note = advance.note,
                        updatedAtEpochMillis = advance.updatedAt,
                        mode = advance.mode,
                    )
                },
                debtPayments = debtPayments.map { payment ->
                    BackupDebtPayment(
                        syncId = payment.syncId,
                        debtorSyncId = debtorSyncIds.requireReference(
                            payment.debtorId,
                            "Debt payment ${payment.syncId}",
                            "debtor",
                        ),
                        amountCents = payment.amountCents,
                        currency = payment.currency,
                        paidAtEpochMillis = payment.paidAt,
                        affectsBalance = payment.affectsBalance,
                        mode = payment.mode,
                    )
                },
                transfers = transfers.map { transfer ->
                    BackupTransfer(
                        syncId = transfer.syncId,
                        amount = MoneyMath.fromCents(transfer.amountCents),
                        dateEpochMillis = transfer.date,
                        isConfirmed = transfer.isConfirmed,
                        goalSyncId = transfer.goalId
                            ?.takeIf { it !in trashedGoalIds }
                            ?.let { goalId ->
                                goalSyncIds.requireReference(goalId, "Transfer ${transfer.syncId}", "goal")
                            },
                        debtorSyncId = transfer.debtId
                            ?.takeIf { it !in trashedDebtorIds }
                            ?.let { debtorId ->
                                debtorSyncIds.requireReference(
                                    debtorId,
                                    "Transfer ${transfer.syncId}",
                                    "debtor",
                                )
                            },
                        debtPaymentSyncId = transfer.debtPaymentId
                            ?.takeIf { it !in trashedPaymentIds }
                            ?.let { paymentId ->
                                paymentSyncIds.requireReference(
                                    paymentId,
                                    "Transfer ${transfer.syncId}",
                                    "debt payment",
                                )
                            },
                        note = transfer.note,
                        mode = transfer.mode,
                    )
                },
                expenses = expenses.map { expense ->
                    val expenseGoalId = expense.goalId
                    val resolvedGoalSyncId = when {
                        expenseGoalId == null -> expense.goalSyncId
                        expenseGoalId in trashedGoalIds -> null
                        else -> goalSyncIds.requireReference(
                            expenseGoalId,
                            "Expense ${expense.syncId}",
                            "goal",
                        )
                    }
                    BackupExpense(
                        syncId = expense.syncId,
                        amount = MoneyMath.fromCents(expense.amountCents),
                        category = expense.category,
                        dateEpochMillis = expense.date,
                        note = expense.note,
                        isConfirmed = expense.isConfirmed,
                        debtorSyncId = expense.debtId
                            ?.takeIf { it !in trashedDebtorIds }
                            ?.let { debtorId ->
                                debtorSyncIds.requireReference(
                                    debtorId,
                                    "Expense ${expense.syncId}",
                                    "debtor",
                                )
                            },
                        debtPaymentSyncId = expense.debtPaymentId
                            ?.takeIf { it !in trashedPaymentIds }
                            ?.let { paymentId ->
                                paymentSyncIds.requireReference(
                                    paymentId,
                                    "Expense ${expense.syncId}",
                                    "debt payment",
                                )
                            },
                        goalSyncId = resolvedGoalSyncId,
                        mode = expense.mode,
                    )
                },
                luckDiaryEntries = luckEntries.map { entry ->
                    BackupLuckDiaryEntry(
                        syncId = entry.syncId,
                        entryDateEpochMillis = entry.entryDate,
                        note = entry.note,
                        amountCents = entry.amountCents,
                        category = entry.category,
                        createdAtEpochMillis = entry.createdAt,
                    )
                },
                clients = clients.map { client ->
                    BackupClient(
                        syncId = client.syncId,
                        name = client.name,
                        phone = client.phone,
                        company = client.company,
                        email = client.email,
                        lastMeetingAtEpochMillis = client.lastMeetingAt,
                        note = client.note,
                        createdAtEpochMillis = client.createdAt,
                        syncUpdatedAtEpochMillis = client.syncUpdatedAt,
                        deleted = client.deleted,
                        mode = client.mode,
                        creditLimitCents = client.creditLimitCents,
                    )
                },
                preferences = preferencesStore.exportPortable(),
                visionImage = visionImageStorage.readCurrent(),
            ),
        )
    }

    private fun Map<Long, String>.requireReference(
        localId: Long,
        owner: String,
        target: String,
    ): String = this[localId]
        ?: throw BackupValidationException("$owner references a missing local $target")
}
