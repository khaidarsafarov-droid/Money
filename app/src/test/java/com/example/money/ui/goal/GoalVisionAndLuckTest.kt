package com.example.money.ui.goal

import com.example.money.domain.model.LuckDiaryEntry
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalVisionAndLuckTest {

    @Test
    fun luckSum_countsOnlyTheCurrentMonth() {
        val now = Calendar.getInstance().apply {
            set(2024, Calendar.MARCH, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val previousMonth = Calendar.getInstance().apply {
            set(2024, Calendar.FEBRUARY, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val entries = listOf(
            LuckDiaryEntry(entryDate = now, note = "now", amountCents = 400L),
            LuckDiaryEntry(entryDate = previousMonth, note = "old", amountCents = 900L),
            LuckDiaryEntry(entryDate = now, note = "blank", amountCents = null),
        )
        assertEquals(400L, sumLuckCentsForMonth(entries, now))
    }

    @Test
    fun copyVisionPhoto_rejectsAnEmptyStream() {
        val file = File.createTempFile("vision", ".jpg")
        try {
            assertFalse(copyVisionPhoto({ ByteArrayInputStream(ByteArray(0)) }, file))
            assertFalse(file.exists())
        } finally {
            file.delete()
        }
    }

    @Test
    fun copyVisionPhoto_writesBytes() {
        val file = File.createTempFile("vision", ".jpg")
        try {
            assertTrue(copyVisionPhoto({ ByteArrayInputStream(byteArrayOf(1, 2, 3)) }, file))
            assertEquals(3L, file.length())
        } finally {
            file.delete()
        }
    }
}
