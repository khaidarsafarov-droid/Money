package com.example.money.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtHistoryFileNamesTest {

    @Test
    fun buildsCleanFileNameFromCyrillicName() {
        val name = DebtHistoryFileNames.statementFileName("Анна Иванова", 1_768_003_200_000L)
        assertTrue(name.startsWith("debt-history-"))
        assertTrue(name.endsWith(".pdf"))
        assertTrue(name.contains("Анна-Иванова"))
        assertTrue(name.matches(Regex("debt-history-.+-\\d{4}-\\d{2}-\\d{2}\\.pdf")))
    }

    @Test
    fun fallsBackWhenNameHasNoLetters() {
        val name = DebtHistoryFileNames.statementFileName("@@@", 0L)
        assertEquals("debt-history-contact-1970-01-01.pdf", name)
    }
}
