package com.example.money.ui.debtors

import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtDueDateUtils
import java.util.Calendar
import java.util.concurrent.TimeUnit

sealed class DebtShortStatus {
    data object Paid : DebtShortStatus()
    data object Today : DebtShortStatus()
    data object Tomorrow : DebtShortStatus()
    data class OverdueDays(val days: Int) : DebtShortStatus()
    data class Date(val millis: Long) : DebtShortStatus()
    data object NoDue : DebtShortStatus()
}

fun debtShortStatus(debtor: Debtor, now: Long = System.currentTimeMillis()): DebtShortStatus {
    if (debtor.isPaid) return DebtShortStatus.Paid
    if (debtor.dateDue <= 0L) return DebtShortStatus.NoDue
    if (DebtDueDateUtils.isDueToday(debtor.dateDue, now)) return DebtShortStatus.Today
    if (DebtDueDateUtils.isOverdue(debtor.dateDue, now)) {
        val days = overdueDayCount(debtor.dateDue, now).coerceAtLeast(1)
        return DebtShortStatus.OverdueDays(days)
    }
    if (isDueTomorrow(debtor.dateDue, now)) return DebtShortStatus.Tomorrow
    return DebtShortStatus.Date(debtor.dateDue)
}

internal fun overdueDayCount(dateDue: Long, now: Long): Int {
    val dueDay = DebtDueDateUtils.startOfDayMillis(dateDue)
    val today = DebtDueDateUtils.startOfDayMillis(now)
    val diff = today - dueDay
    if (diff <= 0L) return 0
    return TimeUnit.MILLISECONDS.toDays(diff).toInt().coerceAtLeast(1)
}

internal fun isDueTomorrow(dateDue: Long, now: Long): Boolean {
    if (dateDue <= 0L) return false
    val tomorrow = Calendar.getInstance().apply {
        timeInMillis = DebtDueDateUtils.startOfDayMillis(now)
        add(Calendar.DAY_OF_YEAR, 1)
    }.timeInMillis
    return DebtDueDateUtils.startOfDayMillis(dateDue) == tomorrow
}
