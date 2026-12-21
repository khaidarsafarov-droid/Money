package com.example.money.ui.goal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.motion.MoneyModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.SavingsGoal
import com.example.money.ui.components.AmountKeypad
import com.example.money.ui.components.DialogImeEffect
import com.example.money.ui.components.applyAmountKey
import com.example.money.ui.theme.MoneyTypeScale
import com.example.money.ui.util.Formatters
import com.example.money.ui.util.InputValidators
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalTopUpSheet(
    goal: SavingsGoal,
    hideAmounts: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amountCents: Long) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }
    val haptic = rememberMoneyHaptic()
    val positiveError = stringResource(R.string.error_amount_positive)
    val previewCents = InputValidators.parseAmount(amountText) ?: 0L
    val previewCurrent = (goal.currentAmountCents + previewCents).coerceAtLeast(0L)
    val previewFraction = if (goal.targetAmountCents <= 0L) {
        0f
    } else {
        (previewCurrent.toFloat() / goal.targetAmountCents.toFloat()).coerceIn(0f, 1f)
    }
    val animatedFraction by animateFloatAsState(targetValue = previewFraction, label = "goalTopUpProgress")

    MoneyModalBottomSheet(
        onDismissRequest = onDismiss,
        contentWindowInsets = { BottomSheetDefaults.windowInsets },
    ) {
        DialogImeEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Text(
                text = Formatters.currencyFromCents(previewCurrent, hide = hideAmounts),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = if (amountText.isBlank()) "0" else amountText,
                style = MoneyTypeScale.amountInput,
                color = if (amountError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            amountError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            AmountKeypad(onKey = {
                amountText = applyAmountKey(amountText, it)
                amountError = null
            })
            Button(
                onClick = {
                    val cents = InputValidators.parseAmount(amountText)
                    if (cents == null || cents <= 0L) {
                        amountError = positiveError
                    } else {
                        haptic(MoneyHaptic.Confirm)
                        onConfirm(cents)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.goal_top_up))
            }
        }
    }
}
