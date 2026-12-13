package com.example.money.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.money.data.sync.SyncIds
import com.example.money.settings.AppMode

@Entity(
    tableName = "debtor",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["client_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["sync_id"], unique = true),
        Index(value = ["contact_lookup_key"]),
        Index(value = ["status"]),
        Index(value = ["date_due"]),
        Index(value = ["debt_type"]),
        Index(value = ["mode"]),
        Index(value = ["client_id"]),
        Index(value = ["is_deleted", "is_staged_delete", "currency_code"]),
        Index(value = ["is_deleted", "deleted_at_utc"]),
    ],
)
data class DebtorEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "sync_id")
    val syncId: String = SyncIds.newId(),
    val name: String,
    @ColumnInfo(name = "target_amount_cents")
    val targetAmountCents: Long,
    @ColumnInfo(name = "current_amount_cents")
    val currentAmountCents: Long = 0,
    val currency: String = "USD",
    val status: String = "ACTIVE",
    @ColumnInfo(name = "debt_type")
    val debtType: String = "CREDITOR",
    @ColumnInfo(name = "affects_balance")
    val affectsBalance: Boolean = false,
    val note: String = "",
    @ColumnInfo(name = "date_given")
    val dateGiven: Long,
    @ColumnInfo(name = "date_due")
    val dateDue: Long,
    @ColumnInfo(name = "loan_category")
    val loanCategory: String = "OTHER",
    /**
     * Reserved. Hidden from the forms so existing rows and migrations stay intact.
     * Not shown in the main UI.
     */
    @ColumnInfo(name = "interest_rate_bps")
    val interestRateBps: Int = 0,
    @ColumnInfo(name = "calendar_event_id")
    val calendarEventId: String? = null,
    @ColumnInfo(name = "calendar_sync_failed")
    val calendarSyncFailed: Boolean = false,
    @ColumnInfo(name = "contact_lookup_key")
    val contactLookupKey: String? = null,
    @ColumnInfo(name = "contact_uri")
    val contactUri: String? = null,
    @ColumnInfo(name = "contact_photo_uri")
    val contactPhotoUri: String? = null,
    val phone: String = "",
    val email: String = "",
    @ColumnInfo(name = "mode", defaultValue = "PERSONAL")
    val mode: String = AppMode.PERSONAL.name,
    @ColumnInfo(name = "client_id")
    val clientId: Long? = null,
    /** ISO currency for this debt. Kept in step with [currency]. */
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
)
