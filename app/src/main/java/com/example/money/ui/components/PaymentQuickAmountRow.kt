package com.example.money.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.money.R
import com.example.money.domain.util.MoneyMath
import com.example.money.domain.util.PaymentQuickAmounts
import com.example.money.ui.theme.MoneySpacing
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.vibrateLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentQuickAmountRow(
    remainingCents: Long,
    currency: String,
    hideAmounts: Boolean,
    onAmount: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
    ) {
        QuickAmountChip(
            label = stringResource(R.string.debt_history_pay_all),
            highlighted = true,
            onClick = {
                vibrateLight(context)
                onAmount(formatAmountInput(remainingCents))
            },
        )
        QuickAmountChip(
            label = stringResource(R.string.quick_payment_half),
            onClick = {
                vibrateLight(context)
                onAmount(formatAmountInput(PaymentQuickAmounts.percentOfRemaining(remainingCents, 50)))
            },
        )
        listOf(5_000L, 10_000L, 50_000L).forEach { cents ->
            if (cents < remainingCents) {
                QuickAmountChip(
                    label = Formatters.currencyFromCents(cents, currency, hide = hideAmounts),
                    onClick = {
                        vibrateLight(context)
                        onAmount(formatAmountInput(cents))
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickAmountChip(
    label: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.heightIn(min = MoneySpacing.minTouchTarget),
        colors = if (highlighted) {
            AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        } else {
            AssistChipDefaults.assistChipColors()
        },
    )
}

internal fun formatAmountInput(cents: Long): String {
    val amount = MoneyMath.fromCents(cents)
    return if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
}
