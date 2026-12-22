package com.example.money.ui.debtors

import com.example.money.domain.model.DebtorFilter

import com.example.money.domain.model.DebtTab

import com.example.money.domain.model.DebtStatus
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtDueDateUtils
import com.example.money.domain.util.DueDateChip
import com.example.money.domain.util.DueDateChips
import com.example.money.domain.util.PaymentQuickAmounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtPhase2HelpersTest {

    private val now = 1_700_000_000_000L

    @Test
    fun swipeEndActionDependsOnDirectionAndPaidState() {
        val owed = debtor(id = 1, type = DebtType.CREDITOR)
        val owe = debtor(id = 2, type = DebtType.DEBTOR)
        val paid = debtor(id = 3, type = DebtType.CREDITOR, paid = true)

        assertEquals(DebtSwipeEndAction.Remind, debtSwipeEndAction(owed))
        assertEquals(DebtSwipeEndAction.Settle, debtSwipeEndAction(owe))
        assertEquals(DebtSwipeEndAction.None, debtSwipeEndAction(paid))
        assertTrue(debtSwipeStartEnabled(owed))
        assertFalse(debtSwipeStartEnabled(paid))
    }

    @Test
    fun groupsDebtsByDueBuckets() {
        val overdue = debtor(id = 1, due = now - 86_400_000L)
        val today = debtor(id = 2, due = DebtDueDateUtils.startOfDayMillis(now) + 12L * 60L * 60L * 1000L)
        val later = debtor(id = 3, due = now + 20L * 86_400_000L)
        val undated = debtor(id = 4, due = 0L)
        val paid = debtor(id = 5, due = now, paid = true)

        val groups = groupDebtorsByDue(listOf(later, paid, undated, today, overdue), now)

        assertEquals(
            listOf(
                DebtDueGroup.OVERDUE,
                DebtDueGroup.TODAY,
                DebtDueGroup.LATER,
                DebtDueGroup.NO_DUE,
                DebtDueGroup.PAID,
            ),
            groups.map { it.first },
        )
        assertEquals(listOf(1L), groups.first { it.first == DebtDueGroup.OVERDUE }.second.map { it.id })
    }

    @Test
    fun paymentQuickAmountsUsePercentOfRemaining() {
        assertEquals(2_500L, PaymentQuickAmounts.percentOfRemaining(10_000L, 25))
        assertEquals(5_000L, PaymentQuickAmounts.percentOfRemaining(10_000L, 50))
        assertEquals(10_000L, PaymentQuickAmounts.percentOfRemaining(10_000L, 100))
        assertEquals(0L, PaymentQuickAmounts.percentOfRemaining(0L, 25))
    }

    @Test
    fun dueDateChipsLandOnNoonOfTheTargetDay() {
        val tomorrow = DueDateChips.millis(DueDateChip.Tomorrow, now)
        val week = DueDateChips.millis(DueDateChip.Week, now)
        val month = DueDateChips.millis(DueDateChip.Month, now)
        assertTrue(tomorrow > now)
        assertTrue(week > tomorrow)
        assertTrue(month > week)
        assertEquals(
            DebtDueDateUtils.startOfDayMillis(now) + 86_400_000L,
            DebtDueDateUtils.startOfDayMillis(tomorrow),
        )
    }

    @Test
    fun allFilterKeepsPaidAndActiveRows() {
        val active = debtor(id = 1)
        val paid = debtor(id = 2, paid = true)
        val result = DebtorListFilter.apply(
            debtors = listOf(active, paid),
            tab = DebtTab.OwesMe,
            filter = DebtorFilter.ALL,
            searchQuery = "",
            now = now,
        )
        assertEquals(setOf(1L, 2L), result.map { it.id }.toSet())
    }

    private fun debtor(
        id: Long,
        due: Long = now + 86_400_000L,
        paid: Boolean = false,
        type: DebtType = DebtType.CREDITOR,
    ): Debtor = Debtor(
        id = id,
        name = "Person $id",
        targetAmountCents = 10_000,
        currentAmountCents = if (paid) 10_000 else 0,
        status = if (paid) DebtStatus.COMPLETED else DebtStatus.ACTIVE,
        debtType = type,
        dateGiven = due - 86_400_000L,
        dateDue = due,
    )
}
