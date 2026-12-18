package com.example.money.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtPhotoDraftsTest {

    private val now = 1_700_000_000_000L

    @Test
    fun parse_keepsValidRowsAndMarksTheBrokenOnes() {
        val result = DebtPhotoDrafts.parse(
            rows = listOf(
                PhotoDraftInput(1, selected = true, name = " Аня ", amountText = "1500", dateText = "", phone = ""),
                PhotoDraftInput(2, selected = true, name = "", amountText = "нет", dateText = "", phone = "1"),
                PhotoDraftInput(3, selected = false, name = "Боря", amountText = "10", dateText = "", phone = ""),
            ),
            now = now,
        )

        assertEquals(listOf("Аня"), result.imported.map { it.name })
        assertEquals(150_000L, result.imported.single().amountCents)
        assertEquals(1, result.issues.size)
        assertEquals(2, result.issues.single().id)
        assertTrue(result.issues.single().nameUnsure)
        assertTrue(result.issues.single().amountUnsure)
    }

    @Test
    fun parse_withNothingSelected_importsNothing() {
        val result = DebtPhotoDrafts.parse(
            rows = listOf(PhotoDraftInput(1, selected = false, name = "Аня", amountText = "10", dateText = "", phone = "")),
            now = now,
        )
        assertTrue(result.imported.isEmpty())
        assertTrue(result.issues.isEmpty())
    }
}
