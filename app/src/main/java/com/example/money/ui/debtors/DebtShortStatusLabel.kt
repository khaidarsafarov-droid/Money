package com.example.money.ui.debtors

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.money.R
import com.example.money.domain.util.Formatters

@Composable
fun debtShortStatusText(status: DebtShortStatus): String = when (status) {
    DebtShortStatus.Paid -> stringResource(R.string.debtor_paid)
    DebtShortStatus.Today -> stringResource(R.string.debt_chip_today)
    DebtShortStatus.Tomorrow -> stringResource(R.string.debt_due_tomorrow)
    is DebtShortStatus.OverdueDays -> stringResource(R.string.debt_status_overdue_days, status.days)
    is DebtShortStatus.Date -> Formatters.dueDateCompact(status.millis)
    DebtShortStatus.NoDue -> stringResource(R.string.debt_status_no_due)
}
