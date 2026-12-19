package com.example.money.ui.clients

import com.example.money.domain.model.Client
import com.example.money.domain.model.DebtStatus
import com.example.money.domain.model.Debtor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3ClientsTest {

    @Test
    fun clientActionsDependOnPhoneAndOpenDebts() {
        val withPhone = Client(id = 1, name = "Анна", phone = "+992900000000")
        val noPhone = Client(id = 2, name = "Борис")
        assertTrue(clientCanCall(withPhone))
        assertFalse(clientCanCall(noPhone))

        val open = debt(1, remainingHint = 400, paid = false)
        val paid = debt(2, remainingHint = 0, paid = true)
        assertEquals(open.id, clientPrimaryPaymentDebt(listOf(paid, open))?.id)
        assertEquals(listOf(open), clientOpenDebts(listOf(paid, open)))
    }

    private fun debt(id: Long, remainingHint: Long, paid: Boolean) = Debtor(
        id = id,
        name = "Долг $id",
        targetAmountCents = 1_000,
        currentAmountCents = 1_000 - remainingHint,
        dateGiven = 1L,
        dateDue = 2L,
        status = if (paid) DebtStatus.COMPLETED else DebtStatus.ACTIVE,
    )
}
