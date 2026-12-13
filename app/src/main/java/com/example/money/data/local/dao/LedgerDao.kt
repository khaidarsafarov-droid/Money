package com.example.money.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.money.data.local.entity.DebtLedgerEntryEntity
import com.example.money.data.local.entity.GoalLedgerEntryEntity
import com.example.money.data.local.entity.SyncTombstoneRecordEntity

@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDebtEntry(entry: DebtLedgerEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGoalEntry(entry: GoalLedgerEntryEntity): Long

    @Query("SELECT COALESCE(SUM(delta_minor), 0) FROM debt_ledger_entries WHERE debt_id = :debtId")
    suspend fun debtBalance(debtId: Long): Long

    @Query("SELECT COALESCE(SUM(delta_minor), 0) FROM goal_ledger_entries WHERE goal_id = :goalId")
    suspend fun goalBalance(goalId: Long): Long

    @Query(
        """
        SELECT COALESCE(MAX(client_seq), 0) FROM debt_ledger_entries WHERE debt_id = :debtId
        """,
    )
    suspend fun nextDebtSeq(debtId: Long): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTombstone(record: SyncTombstoneRecordEntity)

    @Query("DELETE FROM debt_ledger_entries WHERE debt_id = :debtId")
    suspend fun deleteDebtEntries(debtId: Long)

    @Query("DELETE FROM goal_ledger_entries WHERE goal_id = :goalId")
    suspend fun deleteGoalEntries(goalId: Long)
}
