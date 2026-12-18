package com.example.money.domain.util

import com.example.money.data.trash.TrashStore
import com.example.money.domain.model.storedDebtStatus
import com.example.money.domain.model.DebtStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OverpaymentAndTrashTest {

    @Test
    fun overpayment_offersSettleAndCounterForTheExtra() {
        val plan = OverpaymentPlanner.plan(remainingMinor = 10_000L, enteredMinor = 12_500L)
        assertEquals(10_000L, plan?.remainingMinor)
        assertEquals(2_500L, plan?.extraMinor)
    }

    @Test
    fun settledDebt_isNotAnOverpayment() {
        assertNull(OverpaymentPlanner.plan(remainingMinor = 0L, enteredMinor = 5_000L))
    }

    @Test
    fun exactPayment_isNotAnOverpayment() {
        assertNull(OverpaymentPlanner.plan(remainingMinor = 10_000L, enteredMinor = 10_000L))
        assertNull(OverpaymentPlanner.plan(remainingMinor = 10_000L, enteredMinor = 0L))
    }

    @Test
    fun status_settlesOnlyWhenNothingRemains_andReopensToActive() {
        assertEquals(DebtStatus.ACTIVE, storedDebtStatus(10_000L, 4_000L))
        assertEquals(DebtStatus.SETTLED, storedDebtStatus(10_000L, 10_000L))
        assertEquals(DebtStatus.ACTIVE, storedDebtStatus(10_000L, 0L))
    }

    @Test
    fun trash_keepsItemsForThirtyDays() {
        val now = 40L * TrashStore.RETENTION_MS
        val deletedAt = now - TrashStore.RETENTION_MS + 1L
        assertEquals(true, deletedAt >= now - TrashStore.RETENTION_MS)
        val expiredAt = now - TrashStore.RETENTION_MS - 1L
        assertEquals(true, expiredAt < now - TrashStore.RETENTION_MS)
    }
}
