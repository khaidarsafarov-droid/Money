package com.example.money.ui.home

import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtDueDateUtils

data class HomeOverdueFlags(
    val owedToMe: Boolean,
    val iOwe: Boolean,
)

fun homeOverdueFlags(
    debtors: List<Debtor>,
    now: Long = System.currentTimeMillis(),
): HomeOverdueFlags {
    var owedToMe = false
    var iOwe = false
    debtors.forEach { debtor ->
        if (debtor.isPaid || debtor.dateDue <= 0L) return@forEach
        if (!DebtDueDateUtils.isOverdue(debtor.dateDue, now)) return@forEach
        when (debtor.debtType) {
            DebtType.CREDITOR -> owedToMe = true
            DebtType.DEBTOR -> iOwe = true
        }
    }
    return HomeOverdueFlags(owedToMe = owedToMe, iOwe = iOwe)
}
