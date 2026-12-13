package com.example.money.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Immutable debt balance change. [deltaMinor] is never zero.
 * `SUM(delta_minor)` is the remaining balance in minor units.
 */
@Entity(
    tableName = "debt_ledger_entries",
    foreignKeys = [
        ForeignKey(
            entity = DebtorEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["debt_id", "created_at_utc"]),
    ],
)
data class DebtLedgerEntryEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "debt_id")
    val debtId: Long,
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
