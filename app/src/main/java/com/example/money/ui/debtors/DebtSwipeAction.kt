package com.example.money.ui.debtors

import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor

enum class DebtSwipeEndAction {
    Remind,
    Settle,
    None,
}

fun debtSwipeEndAction(debtor: Debtor): DebtSwipeEndAction = when {
    debtor.isPaid -> DebtSwipeEndAction.None
    debtor.debtType == DebtType.CREDITOR -> DebtSwipeEndAction.Remind
    else -> DebtSwipeEndAction.Settle
}

fun debtSwipeStartEnabled(debtor: Debtor): Boolean = !debtor.isPaid
