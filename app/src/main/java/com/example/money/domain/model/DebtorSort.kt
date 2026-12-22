package com.example.money.domain.model

import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtDueDateUtils
import com.example.money.settings.AppMode

/**
 * Overdue first (oldest due date on top), then active by due date (nearest on top),
 * then debts with no due date, then paid.
 */
object DebtorSort {

    fun sort(
        debtors: List<Debtor>,
        now: Long = System.currentTimeMillis(),
        mode: DebtorSortMode = DebtorSortMode.DUE_DATE,
    ): List<Debtor> = when (mode) {
        DebtorSortMode.DUE_DATE -> debtors.sortedWith(
            compareBy<Debtor> { rank(it, now) }
                .thenBy { it.dateDue }
                .thenByDescending { it.id },
        )
        DebtorSortMode.AMOUNT_DESC -> debtors.sortedWith(
            compareByDescending<Debtor> { if (it.isPaid) it.targetAmountCents else it.remainingAmountCents }
                .thenBy { it.name.lowercase() }
                .thenByDescending { it.id },
        )
        DebtorSortMode.NAME_ASC -> debtors.sortedWith(
            compareBy<Debtor> { it.name.lowercase() }
                .thenByDescending { it.id },
        )
    }

    internal fun rank(debtor: Debtor, now: Long): Int = if (debtor.mode == AppMode.PROFESSIONAL) {
        when {
            debtor.isPaid -> 4
            debtor.dateDue <= 0L -> 3
            DebtDueDateUtils.isDueToday(debtor.dateDue, now) -> 0
            DebtDueDateUtils.isOverdue(debtor.dateDue, now) -> 1
            else -> 2
        }
    } else {
        when {
            debtor.isPaid -> 3
            debtor.dateDue <= 0L -> 2
            DebtDueDateUtils.isOverdue(debtor.dateDue, now) -> 0
            else -> 1
        }
    }
}
