package com.example.money.data.trash

import org.junit.Assert.assertEquals
import org.junit.Test

class TrashRetentionTest {

    @Test
    fun daysRemaining_countsWholeDaysLeftOutOfThirty() {
        val deletedAt = 1_000L
        assertEquals(30, TrashStore.daysRemaining(deletedAt, deletedAt))
        assertEquals(29, TrashStore.daysRemaining(deletedAt, deletedAt + 24L * 60 * 60 * 1000 + 1))
        assertEquals(1, TrashStore.daysRemaining(deletedAt, deletedAt + TrashStore.RETENTION_MS - 1))
        assertEquals(0, TrashStore.daysRemaining(deletedAt, deletedAt + TrashStore.RETENTION_MS))
        assertEquals(0, TrashStore.daysRemaining(0L, deletedAt))
    }
}
