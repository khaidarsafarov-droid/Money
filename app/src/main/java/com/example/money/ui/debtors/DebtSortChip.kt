package com.example.money.ui.debtors

import com.example.money.domain.model.DebtorSortMode

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import com.example.money.ui.components.MoneyDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.money.R

@Composable
fun DebtSortChip(
    sortMode: DebtorSortMode,
    onSortModeChange: (DebtorSortMode) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        MoneyFilterChip(
            selected = sortMode != DebtorSortMode.DUE_DATE,
            onClick = { open = true },
            label = { Text(stringResource(sortMode.labelRes)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                    contentDescription = stringResource(R.string.debt_sort_due),
                )
            },
        )
        MoneyDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DebtorSortMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(stringResource(mode.labelRes)) },
                    onClick = {
                        open = false
                        onSortModeChange(mode)
                    },
                )
            }
        }
    }
}
