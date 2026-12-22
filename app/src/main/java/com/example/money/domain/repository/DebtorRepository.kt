package com.example.money.domain.repository

import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.OverpaymentResult
import com.example.money.domain.model.Expense
import com.example.money.domain.model.Transfer
import com.example.money.domain.model.DebtTab
import com.example.money.domain.model.DebtorFilter
import kotlinx.coroutines.flow.Flow

interface DebtorRepository {

    fun getAllDebtors(): Flow<List<Debtor>>

    fun getActiveDebtors(): Flow<List<Debtor>>

    /** SQL-backed list for tab/filter/search — avoids loading full table into memory. */
    fun observeFilteredDebtors(
        tab: DebtTab,
        filter: DebtorFilter,
        searchQuery: String,
        now: Long = System.currentTimeMillis(),
    ): Flow<List<Debtor>>

    suspend fun addDebtor(debtor: Debtor): Long

    /** Gives more money to an existing debt. Increases that debt instead of creating another one. */
    suspend fun addDebtAdvance(
        debtId: Long,
        amountCents: Long,
        givenAt: Long,
        note: String,
        dateDue: Long? = null,
        phone: String? = null,
    ): Boolean

    suspend fun updateDebtor(debtor: Debtor, previousAffectsBalance: Boolean)

    suspend fun processDebtPayment(
        debtId: Long,
        paymentCents: Long,
        affectsBalance: Boolean,
        paidAt: Long = System.currentTimeMillis(),
    ): Boolean

    /** Same write as [processDebtPayment]. Returns the stored payment id so the caller can undo it. */
    suspend fun recordDebtPayment(
        debtId: Long,
        paymentCents: Long,
        affectsBalance: Boolean,
        paidAt: Long = System.currentTimeMillis(),
    ): Long?

    suspend fun undoDebtPayment(debtId: Long, paymentId: Long)

    /** Changes amount/date of an existing payment and recalculates the remaining balance. */
    suspend fun updateDebtPayment(
        debtId: Long,
        paymentId: Long,
        amountCents: Long,
        paidAt: Long,
    ): Boolean

    suspend fun updateDebtAdvance(
        debtId: Long,
        advanceId: Long,
        amountCents: Long,
        givenAt: Long,
        note: String,
    ): Boolean

    suspend fun deleteDebtAdvance(debtId: Long, advanceId: Long): Boolean

    /** Pays the exact remainder and opens an opposite debt for [extraCents]. */
    suspend fun openCounterDebt(debtId: Long, extraCents: Long): Long?

    /**
     * Re-reads the remainder inside the write lock, then either settles it or
     * opens a counter-debt for the extra computed from [enteredCents].
     */
    suspend fun resolveOverpayment(
        debtId: Long,
        enteredCents: Long,
        openCounter: Boolean,
    ): OverpaymentResult

    suspend fun getDebtorById(id: Long): Debtor?

    suspend fun markAsPaid(id: Long, affectsBalance: Boolean = false)

    suspend fun deleteDebtor(debtor: Debtor)

    /** Puts a trashed debt back. Bumps [com.example.money.data.local.entity.DebtorEntity.logicalClock] and enqueues the row. */
    suspend fun restoreFromTrash(id: Long)

    /** Hide [debtor] from lists until [unstageDelete] or [commitStagedDeletes]. */
    fun stageDelete(debtor: Debtor)

    fun unstageDelete(id: Long)

    fun hasStagedDeletes(): Boolean

    fun stagedDebtors(): List<Debtor>

    suspend fun commitStagedDeletes()

    suspend fun handleTransferDeleted(transfer: Transfer)

    suspend fun handleExpenseDeleted(expense: Expense)
}
