package com.example.money.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.money.R
import com.example.money.domain.util.MoneyMath
import com.example.money.domain.util.PaymentQuickAmounts
import com.example.money.ui.theme.MoneySpacing
import com.example.money.ui.util.Formatters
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
            label = stringResource(R.string.debt_payment_chip_25),
            onClick = {
                vibrateLight(context)
                onAmount(formatAmountInput(PaymentQuickAmounts.percentOfRemaining(remainingCents, 25)))
            },
        )
        QuickAmountChip(
            label = stringResource(R.string.debt_payment_chip_50),
            onClick = {
                vibrateLight(context)
                onAmount(formatAmountInput(PaymentQuickAmounts.percentOfRemaining(remainingCents, 50)))
            },
        )
        QuickAmountChip(
            label = stringResource(R.string.debt_history_pay_all) + " · " +
                Formatters.currencyFromCents(remainingCents, currency, hide = hideAmounts),
            onClick = {
                vibrateLight(context)
                onAmount(formatAmountInput(remainingCents))
            },
        )
    }
}

@Composable
private fun QuickAmountChip(
    label: String,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.heightIn(min = MoneySpacing.minTouchTarget),
    )
}

internal fun formatAmountInput(cents: Long): String {
    val amount = MoneyMath.fromCents(cents)
    return if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
}
