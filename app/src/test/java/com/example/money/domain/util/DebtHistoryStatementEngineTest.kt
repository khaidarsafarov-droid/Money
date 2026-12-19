package com.example.money.domain.util

import com.example.money.domain.model.DebtAdvance
import com.example.money.domain.model.DebtHistoryEntryKind
import com.example.money.domain.model.DebtPayment
import com.example.money.domain.model.DebtStatus
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtHistoryStatementEngineTest {

    @Test
    fun creditorHistoryTracksBorrowAndPartialRepayment() {
        val anna = debtor(
            id = 1,
            name = "Анна",
            type = DebtType.CREDITOR,
            target = 20_000,
            current = 5_000,
            advances = listOf(advance(1, 20_000, 1_000, "на продукты")),
            payments = listOf(payment(1, 5_000, 2_000)),
        )

        val statement = DebtHistoryStatementEngine.build("Анна", listOf(anna), generatedAt = 9_000)

        assertEquals(2, statement.entries.size)
        assertEquals(DebtHistoryEntryKind.ADVANCE, statement.entries[0].kind)
        assertEquals("на продукты", statement.entries[0].note)
        assertEquals(20_000, statement.entries[0].runningTheyOweMeCents)
        assertEquals(DebtHistoryEntryKind.PAYMENT, statement.entries[1].kind)
        assertEquals(15_000, statement.entries[1].runningTheyOweMeCents)
        assertEquals(20_000, statement.summaries.single().theyBorrowedCents)
        assertEquals(5_000, statement.summaries.single().theyRepaidCents)
        assertEquals(15_000, statement.summaries.single().theyOweMeRemainingCents)
    }

    @Test
    fun debtorHistoryTracksMoneyIBorrowedAndReturned() {
        val ivan = debtor(
            id = 2,
            name = "Иван",
            type = DebtType.DEBTOR,
            target = 10_000,
            current = 4_000,
            payments = listOf(payment(2, 4_000, 3_000)),
        )

        val statement = DebtHistoryStatementEngine.build("Иван", listOf(ivan), generatedAt = 9_000)

        assertEquals(DebtType.DEBTOR, statement.entries.first().debtType)
        assertEquals(10_000, statement.summaries.single().iBorrowedCents)
        assertEquals(4_000, statement.summaries.single().iRepaidCents)
        assertEquals(6_000, statement.summaries.single().iOweThemRemainingCents)
        assertEquals(6_000, statement.entries.last().runningIOweThemCents)
    }

    @Test
    fun multipleDebtsAndMixedDirectionsStayOnOneStatement() {
        val first = debtor(
            id = 1,
            name = "Мария",
            type = DebtType.CREDITOR,
            target = 8_000,
            current = 8_000,
            status = DebtStatus.SETTLED,
            lookupKey = "maria",
            payments = listOf(payment(1, 8_000, 2_000)),
            dateGiven = 1_000,
        )
        val second = debtor(
            id = 2,
            name = "Мария",
            type = DebtType.CREDITOR,
            target = 3_000,
            current = 1_000,
            lookupKey = "maria",
            payments = listOf(payment(2, 1_000, 4_000)),
            dateGiven = 3_000,
        )
        val reverse = debtor(
            id = 3,
            name = "Мария",
            type = DebtType.DEBTOR,
            target = 2_000,
            current = 0,
            lookupKey = "maria",
            dateGiven = 5_000,
        )
        val other = debtor(id = 4, name = "Олег", type = DebtType.CREDITOR, target = 1_000, lookupKey = "oleg")

        val grouped = DebtHistoryStatementEngine.debtsForPerson(listOf(first, second, reverse, other), second)
        val statement = DebtHistoryStatementEngine.build("Мария", grouped, generatedAt = 9_000)

        assertEquals(3, grouped.size)
        assertEquals(listOf(1L, 2L, 3L), grouped.map { it.id })
        assertEquals(2_000, statement.summaries.single().theyOweMeRemainingCents)
        assertEquals(2_000, statement.summaries.single().iOweThemRemainingCents)
        assertEquals(0, statement.summaries.single().netTheyOweMeCents)
        assertTrue(statement.summaries.single().hasBothDirections)
        assertEquals(11_000, statement.summaries.single().theyBorrowedCents)
        assertEquals(9_000, statement.summaries.single().theyRepaidCents)
    }

    @Test
    fun personWithoutContactStillGroupsByName() {
        val first = debtor(id = 1, name = "Анна Иванова", type = DebtType.CREDITOR, target = 1_000)
        val second = debtor(id = 2, name = "анна иванова", type = DebtType.DEBTOR, target = 500)
        val other = debtor(id = 3, name = "Пётр", type = DebtType.CREDITOR, target = 700)

        val grouped = DebtHistoryStatementEngine.debtsForPerson(listOf(first, second, other), first)

        assertEquals(setOf(1L, 2L), grouped.map { it.id }.toSet())
    }

    @Test
    fun multiCurrencySummariesStaySeparate() {
        val usd = debtor(id = 1, name = "Alex", type = DebtType.CREDITOR, target = 5_000, currency = "USD")
        val eur = debtor(id = 2, name = "Alex", type = DebtType.CREDITOR, target = 2_000, currency = "EUR")

        val statement = DebtHistoryStatementEngine.build("Alex", listOf(usd, eur), generatedAt = 1)

        assertEquals(listOf("USD", "EUR"), statement.summaries.map { it.currency })
        assertEquals(5_000, statement.summaries[0].theyOweMeRemainingCents)
        assertEquals(2_000, statement.summaries[1].theyOweMeRemainingCents)
    }

    @Test
    fun contactLookupCollectsEveryDebtForThatKey() {
        val debts = listOf(
            debtor(id = 1, name = "Анна", type = DebtType.CREDITOR, target = 1_000, lookupKey = "abc"),
            debtor(id = 2, name = "Анна", type = DebtType.DEBTOR, target = 400, lookupKey = "abc"),
            debtor(id = 3, name = "Боб", type = DebtType.CREDITOR, target = 200, lookupKey = "xyz"),
        )

        val grouped = DebtHistoryStatementEngine.debtsForContact(debts, "abc")

        assertEquals(2, grouped.size)
    }

    private fun debtor(
        id: Long,
        name: String,
        type: DebtType,
        target: Long,
        current: Long = 0,
        status: DebtStatus = DebtStatus.ACTIVE,
        lookupKey: String? = null,
        currency: String = "USD",
        dateGiven: Long = 1_000L,
        advances: List<DebtAdvance> = emptyList(),
        payments: List<DebtPayment> = emptyList(),
    ) = Debtor(
        id = id,
        name = name,
        targetAmountCents = target,
        currentAmountCents = current,
        currency = currency,
        status = status,
        debtType = type,
        dateGiven = dateGiven,
        dateDue = dateGiven + 1_000,
        contactLookupKey = lookupKey,
        advances = advances,
        paymentHistory = payments,
    )

    private fun advance(debtorId: Long, amount: Long, at: Long, note: String) = DebtAdvance(
        debtorId = debtorId,
        amountCents = amount,
        currency = "USD",
        givenAt = at,
        note = note,
    )

    private fun payment(debtorId: Long, amount: Long, at: Long) = DebtPayment(
        debtorId = debtorId,
        amountCents = amount,
        currency = "USD",
        paidAt = at,
    )
}
