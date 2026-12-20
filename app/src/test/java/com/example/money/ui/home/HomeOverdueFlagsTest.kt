package com.example.money.ui.home

import com.example.money.domain.model.DebtStatus
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeOverdueFlagsTest {

    private val now = 1_800_000_000_000L

    @Test
    fun flagsEachDirectionSeparately() {
        val flags = homeOverdueFlags(
            debtors = listOf(
                debtor(1, DebtType.CREDITOR, now - 86_400_000L),
                debtor(2, DebtType.DEBTOR, now + 86_400_000L),
            ),
            now = now,
        )
        assertTrue(flags.owedToMe)
        assertFalse(flags.iOwe)
    }

    @Test
    fun paidAndUndatedDebtsDoNotFlag() {
        val flags = homeOverdueFlags(
            debtors = listOf(
                debtor(1, DebtType.CREDITOR, now - 86_400_000L, paid = true),
                debtor(2, DebtType.DEBTOR, 0L),
            ),
            now = now,
        )
        assertFalse(flags.owedToMe)
        assertFalse(flags.iOwe)
    }

    private fun debtor(id: Long, type: DebtType, due: Long, paid: Boolean = false) = Debtor(
        id = id,
        name = "Тест",
        targetAmountCents = 5_000,
        currentAmountCents = if (paid) 5_000 else 0,
        status = if (paid) DebtStatus.SETTLED else DebtStatus.ACTIVE,
        debtType = type,
        dateGiven = 1L,
        dateDue = due,
    )
}
