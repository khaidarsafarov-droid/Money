package com.example.money.domain.repository

import com.example.money.domain.model.BudgetSummary
import com.example.money.domain.model.CategorySpend
import com.example.money.domain.model.Expense
import com.example.money.domain.model.Transfer
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {

    fun getTransfers(): Flow<List<Transfer>>

    fun getExpenses(): Flow<List<Expense>>

    fun observeBudgetSummary(): Flow<BudgetSummary>

    fun observeCategorySpend(startMillis: Long, endMillisExclusive: Long): Flow<List<CategorySpend>>

    fun observePendingCount(): Flow<Int>

    suspend fun addDeposit(transfer: Transfer): Long

    suspend fun addGoalTransfer(transfer: Transfer): Long

    suspend fun addTransfer(transfer: Transfer): Long

    suspend fun addExpense(expense: Expense): Long

    /** Inserts a goal transfer only when unallocated cash covers it, in one transaction. */
    suspend fun addGoalTransferIfAffordable(transfer: Transfer): Boolean

    suspend fun addExpenseIfAffordable(expense: Expense): Boolean

    suspend fun confirmTransfer(id: Long)

    suspend fun confirmExpense(id: Long)

    suspend fun deleteTransfer(transfer: Transfer)

    suspend fun deleteExpense(expense: Expense)
}
