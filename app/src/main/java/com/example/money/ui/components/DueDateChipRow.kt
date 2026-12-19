package com.example.money.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.money.R
import com.example.money.domain.util.DebtDueDateUtils
import com.example.money.domain.util.DueDateChip
import com.example.money.domain.util.DueDateChips
import com.example.money.ui.theme.MoneySpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DueDateChipRow(
    selectedDueMillis: Long,
    onDueSelected: (Long) -> Unit,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
) {
    val tomorrow = DueDateChips.millis(DueDateChip.Tomorrow, now)
    val week = DueDateChips.millis(DueDateChip.Week, now)
    val month = DueDateChips.millis(DueDateChip.Month, now)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
    ) {
        DueChip(
            label = stringResource(R.string.debt_due_tomorrow),
            selected = sameDay(selectedDueMillis, tomorrow),
            onClick = { onDueSelected(tomorrow) },
        )
        DueChip(
            label = stringResource(R.string.debt_due_week),
            selected = sameDay(selectedDueMillis, week),
            onClick = { onDueSelected(week) },
        )
        DueChip(
            label = stringResource(R.string.debt_due_month),
            selected = sameDay(selectedDueMillis, month),
            onClick = { onDueSelected(month) },
        )
        DueChip(
            label = stringResource(R.string.debt_due_pick),
            selected = selectedDueMillis > 0L &&
                !sameDay(selectedDueMillis, tomorrow) &&
                !sameDay(selectedDueMillis, week) &&
                !sameDay(selectedDueMillis, month),
            onClick = onPickDate,
        )
    }
}

@Composable
private fun DueChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    MoneyFilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

private fun sameDay(a: Long, b: Long): Boolean =
    a > 0L && b > 0L && DebtDueDateUtils.startOfDayMillis(a) == DebtDueDateUtils.startOfDayMillis(b)
