package com.example.money.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.money.data.sync.SyncIds
import com.example.money.settings.AppMode

@Entity(
    tableName = "savings_goal",
    indices = [
        Index(value = ["sync_id"], unique = true),
        Index(value = ["mode"]),
        Index(value = ["is_deleted", "is_staged_delete", "currency_code"]),
        Index(value = ["is_deleted", "deleted_at_utc"]),
    ],
)
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "sync_id")
    val syncId: String = SyncIds.newId(),
    val name: String = "",
    @ColumnInfo(name = "target_amount_cents")
    val targetAmountCents: Long,
    @ColumnInfo(name = "current_amount_cents")
    val currentAmountCents: Long = 0,
    val currency: String = "USD",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "deadline_ms")
    val deadlineMillis: Long? = null,
    @ColumnInfo(name = "kind", defaultValue = "MONEY")
    val kind: String = "MONEY",
    @ColumnInfo(name = "mode", defaultValue = "PERSONAL")
    val mode: String = AppMode.PERSONAL.name,
    /** ISO currency for this goal. Kept in step with [currency]. */
    @ColumnInfo(name = "currency_code", defaultValue = "'USD'")
    val currencyCode: String = "USD",
    @ColumnInfo(name = "is_deleted", defaultValue = "0")
    val isDeleted: Boolean = false,
    @ColumnInfo(name = "deleted_at_utc")
    val deletedAtUtc: Long? = null,
    @ColumnInfo(name = "is_staged_delete", defaultValue = "0")
    val isStagedDelete: Boolean = false,
    @ColumnInfo(name = "staged_until_utc")
    val stagedUntilUtc: Long? = null,
    @ColumnInfo(name = "logical_clock", defaultValue = "1")
    val logicalClock: Long = 1,
    @ColumnInfo(name = "updated_at_utc", defaultValue = "0")
    val updatedAtUtc: Long = 0,
    @ColumnInfo(name = "origin_device_id", defaultValue = "''")
    val originDeviceId: String = "",
) {
    /** Для обратной совместимости с логикой бюджета (double). */
    val targetAmount: Double
        get() = targetAmountCents / 100.0
}
