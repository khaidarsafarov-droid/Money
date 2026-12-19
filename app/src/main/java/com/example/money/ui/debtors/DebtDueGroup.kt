package com.example.money.ui.debtors

import com.example.money.R
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtDueDateUtils
import com.example.money.domain.util.HomeDebtStatusEngine

enum class DebtDueGroup(val titleRes: Int) {
    OVERDUE(R.string.debt_group_overdue),
    TODAY(R.string.debt_group_today),
    THIS_WEEK(R.string.debt_group_week),
    LATER(R.string.debt_group_later),
    NO_DUE(R.string.debt_group_no_due),
    PAID(R.string.debt_group_paid),
}

fun debtDueGroup(debtor: Debtor, now: Long = System.currentTimeMillis()): DebtDueGroup = when {
    debtor.isPaid -> DebtDueGroup.PAID
    debtor.dateDue <= 0L -> DebtDueGroup.NO_DUE
    DebtDueDateUtils.isOverdue(debtor.dateDue, now) -> DebtDueGroup.OVERDUE
    DebtDueDateUtils.isDueToday(debtor.dateDue, now) -> DebtDueGroup.TODAY
    DebtDueDateUtils.isDueWithinDays(debtor.dateDue, HomeDebtStatusEngine.WEEK_DAYS, now) ->
        DebtDueGroup.THIS_WEEK
    else -> DebtDueGroup.LATER
}

fun groupDebtorsByDue(
    debtors: List<Debtor>,
    now: Long = System.currentTimeMillis(),
): List<Pair<DebtDueGroup, List<Debtor>>> {
    val grouped = debtors.groupBy { debtDueGroup(it, now) }
    return DebtDueGroup.entries.mapNotNull { group ->
        grouped[group]?.takeIf { it.isNotEmpty() }?.let { group to it }
    }
}
