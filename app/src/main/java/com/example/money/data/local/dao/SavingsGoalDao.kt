package com.example.money.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.money.data.local.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {

    @Query("SELECT * FROM savings_goal WHERE mode = :mode AND is_deleted = 0 AND is_staged_delete = 0 ORDER BY updated_at DESC")
    fun observeAllGoals(mode: String): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goal WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Query("SELECT * FROM savings_goal WHERE sync_id = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): SavingsGoalEntity?

    @Insert
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: SavingsGoalEntity)

    @Delete
    suspend fun delete(goal: SavingsGoalEntity)

    @Query("SELECT * FROM savings_goal ORDER BY updated_at DESC")
    suspend fun getAllGoalsOnce(): List<SavingsGoalEntity>

    @Query("DELETE FROM savings_goal")
    suspend fun clearAll()

    @Query(
        """
        UPDATE savings_goal
        SET is_staged_delete = 1, staged_until_utc = :untilUtc, updated_at_utc = :now
        WHERE id = :id AND is_deleted = 0
        """,
    )
    suspend fun markStaged(id: Long, untilUtc: Long, now: Long)

    @Query(
        """
        UPDATE savings_goal
        SET is_staged_delete = 0, staged_until_utc = NULL
        WHERE id = :id
        """,
    )
    suspend fun clearStaged(id: Long)

    @Query(
        """
        UPDATE savings_goal
        SET is_deleted = 1,
            deleted_at_utc = :now,
            is_staged_delete = 0,
            staged_until_utc = NULL,
            logical_clock = logical_clock + 1,
            updated_at_utc = :now
        WHERE id = :id
        """,
    )
    suspend fun softDelete(id: Long, now: Long)

    @Query("SELECT * FROM savings_goal WHERE is_deleted = 1 ORDER BY deleted_at_utc DESC")
    suspend fun getDeleted(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goal WHERE is_deleted = 1 ORDER BY deleted_at_utc DESC")
    fun observeDeleted(): Flow<List<SavingsGoalEntity>>

    @Query(
        """
        UPDATE savings_goal
        SET is_deleted = 0, deleted_at_utc = NULL, logical_clock = logical_clock + 1,
            updated_at_utc = :now, updated_at = :now
        WHERE id = :id
        """,
    )
    suspend fun restore(id: Long, now: Long)

    @Query(
        """
        SELECT * FROM savings_goal
        WHERE is_deleted = 1 AND deleted_at_utc IS NOT NULL AND deleted_at_utc < :cutoff
        """,
    )
    suspend fun expired(cutoff: Long): List<SavingsGoalEntity>
}
