package com.example.money.ui.debtors

import com.example.money.domain.model.DebtStatus
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DebtShortStatusTest {

    private fun debtor(due: Long, paid: Boolean = false) = Debtor(
        id = 1,
        name = "Анна",
        targetAmountCents = 10_000,
        currentAmountCents = if (paid) 10_000 else 0,
        status = if (paid) DebtStatus.SETTLED else DebtStatus.ACTIVE,
        debtType = DebtType.CREDITOR,
        dateGiven = 1L,
        dateDue = due,
    )

    @Test
    fun unpaidWithoutDueDateIsNoDue() {
        assertEquals(DebtShortStatus.NoDue, debtShortStatus(debtor(0L), now = noon(2026, 5, 15)))
    }

    @Test
    fun dueTodayAndTomorrowUseShortLabels() {
        val today = noon(2026, 5, 15)
        assertEquals(DebtShortStatus.Today, debtShortStatus(debtor(today), now = today))
        assertEquals(DebtShortStatus.Tomorrow, debtShortStatus(debtor(noon(2026, 5, 16)), now = today))
    }

    @Test
    fun overdueCountsWholeDays() {
        val status = debtShortStatus(debtor(noon(2026, 5, 13)), now = noon(2026, 5, 15))
        assertTrue(status is DebtShortStatus.OverdueDays)
        assertEquals(2, (status as DebtShortStatus.OverdueDays).days)
    }

    @Test
    fun laterDueDateKeepsTheTimestamp() {
        val due = noon(2026, 5, 20)
        val status = debtShortStatus(debtor(due), now = noon(2026, 5, 15))
        assertEquals(DebtShortStatus.Date(due), status)
    }

    private fun noon(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
