package com.example.money.ui.util

import com.example.money.domain.util.Formatters

import java.util.Calendar
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, qualifiers = "ru")
class MonthYearFormatTest {

    @Test
    fun russianMonthYear_usesStandaloneNominativeAndCapitalizes() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ru"))
        try {
            val march = Calendar.getInstance().apply {
                set(2024, Calendar.MARCH, 15, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val text = Formatters.monthYear(march)
            assertTrue(text.first().isUpperCase())
            assertTrue(text.contains("2024"))
            assertFalse(text.contains("марта"))
            assertEquals("Март 2024", text)
        } finally {
            Locale.setDefault(previous)
        }
    }
}
