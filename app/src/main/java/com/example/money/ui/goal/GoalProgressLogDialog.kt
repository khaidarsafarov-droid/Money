package com.example.money.ui.goal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.ui.components.DatePickerField
import com.example.money.ui.components.MoneyFormSheet
import com.example.money.ui.components.MoneyTextField
import com.example.money.ui.components.bringIntoViewOnFocus
import com.example.money.ui.motion.rememberValidationShake
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.InputValidators
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic

/**
 * Money goals record an amount on that goal and an optional completed task.
 * Any other goal records only the task.
 */
@Composable
fun GoalProgressLogDialog(
    goal: SavingsGoal,
    hideAmounts: Boolean,
    onDismiss: () -> Unit,
    onSave: (amountCents: Long?, note: String, dateMillis: Long) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var error by remember { mutableStateOf<String?>(null) }
    val shake = rememberValidationShake()
    val haptic = rememberMoneyHaptic()
    val needInput = stringResource(R.string.goal_log_need_input)
    val badAmount = stringResource(R.string.error_amount_positive)
    val tracksMoney = goal.kind == GoalKind.MONEY

    MoneyFormSheet(
        title = stringResource(R.string.goal_log_title, goal.name),
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.goal_log_save),
        shakeTrigger = shake.trigger,
        onConfirm = {
            val trimmedNote = note.trim()
            val amount = if (tracksMoney) {
                amountText.trim().takeIf { it.isNotEmpty() }?.let { raw ->
                    InputValidators.parseAmount(raw)
                }
            } else {
                null
            }
            if (tracksMoney && amountText.isNotBlank() && amount == null) {
                error = badAmount
                shake.shake()
                return@MoneyFormSheet
            }
            if (amount == null && trimmedNote.isEmpty()) {
                error = needInput
                shake.shake()
                return@MoneyFormSheet
            }
            haptic(MoneyHaptic.Confirm)
            onSave(amount, trimmedNote, date)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tracksMoney) {
                Text(
                    text = stringResource(
                        R.string.goal_saved_progress,
                        Formatters.currencyFromCents(goal.currentAmountCents, goal.currency, hide = hideAmounts),
                        Formatters.currencyFromCents(goal.targetAmountCents, goal.currency, hide = hideAmounts),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                MoneyTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        error = null
                    },
                    label = stringResource(R.string.goal_log_amount),
                    isError = error != null,
                    supportingText = error,
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = {
                    note = it
                    error = null
                },
                label = { Text(stringResource(R.string.goal_log_note)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            if (tracksMoney) {
                DatePickerField(
                    label = stringResource(R.string.field_date),
                    selectedDateMillis = date,
                    onDateSelected = { date = it },
                )
            }
        }
    }
}
