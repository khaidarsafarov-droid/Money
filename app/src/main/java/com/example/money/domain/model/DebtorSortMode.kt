package com.example.money.domain.model

import com.example.money.R

enum class DebtorSortMode(val labelRes: Int) {
    DUE_DATE(R.string.debt_sort_due),
    AMOUNT_DESC(R.string.debt_sort_amount),
    NAME_ASC(R.string.debt_sort_name),
}
