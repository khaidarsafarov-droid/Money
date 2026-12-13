package com.example.money.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

/**
 * Permanent deletion marker. Written when a soft-deleted row is purged,
 * not when it first moves to trash.
 */
@Entity(
    tableName = "sync_tombstones",
    primaryKeys = ["entity_type", "entity_id"],
    indices = [
        Index(value = ["logical_clock"]),
    ],
)
data class SyncTombstoneRecordEntity(
    @ColumnInfo(name = "entity_type")
    val entityType: String,
    @ColumnInfo(name = "entity_id")
    val entityId: String,
    @ColumnInfo(name = "deleted_at_utc")
    val deletedAtUtc: Long,
    @ColumnInfo(name = "logical_clock")
    val logicalClock: Long,
    @ColumnInfo(name = "origin_device_id")
    val originDeviceId: String,
)
