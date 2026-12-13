package com.example.money.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Immutable goal balance change. [deltaMinor] is never zero.
 * `SUM(delta_minor)` is the saved amount in minor units.
 */
@Entity(
    tableName = "goal_ledger_entries",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["goal_id", "created_at_utc"]),
    ],
)
data class GoalLedgerEntryEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "goal_id")
    val goalId: Long,
    val op: String,
    @ColumnInfo(name = "delta_minor")
    val deltaMinor: Long,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    @ColumnInfo(name = "created_at_utc")
    val createdAtUtc: Long,
    @ColumnInfo(name = "client_seq")
    val clientSeq: Long,
    @ColumnInfo(name = "logical_clock")
    val logicalClock: Long,
) {
    init {
        require(deltaMinor != 0L) { "delta_minor must not be 0" }
    }
}
