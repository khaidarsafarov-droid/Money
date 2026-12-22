package com.example.money.domain.model

import com.example.money.R
import com.example.money.domain.model.DebtType

enum class DebtTab(val titleRes: Int) {
    OwesMe(R.string.debt_tab_owes_me),
    IOwe(R.string.debt_tab_i_owe),
    Calendar(R.string.debt_tab_calendar),
    ;

    companion object {
        fun forDebtType(debtType: DebtType): DebtTab = when (debtType) {
            DebtType.CREDITOR -> OwesMe
            DebtType.DEBTOR -> IOwe
        }
    }
}

enum class DebtorFilter(val labelRes: Int) {
    ALL(R.string.debt_filter_all),
    ACTIVE(R.string.debt_filter_active),
    OVERDUE(R.string.debt_filter_overdue),
    DUE_SOON(R.string.debt_filter_soon),
    PAID(R.string.debt_filter_paid),
}
