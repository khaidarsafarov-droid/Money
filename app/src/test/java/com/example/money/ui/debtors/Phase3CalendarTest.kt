package com.example.money.ui.debtors

import com.example.money.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ru-rRU", application = android.app.Application::class)
class Phase3CalendarTest {

    @Test
    fun calendarKeepsTodayLabelFromPhase2() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals("Сегодня", context.getString(R.string.calendar_today))
        assertEquals("Предыдущий месяц", context.getString(R.string.calendar_prev_month))
    }
}
