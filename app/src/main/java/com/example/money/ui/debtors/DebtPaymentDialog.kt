package com.example.money.ui.debtors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.money.R
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtExtraPaymentEngine
import com.example.money.domain.util.MoneyMath
import com.example.money.ui.components.AmountKeypad
import com.example.money.ui.components.MoneyFormSheet
import com.example.money.ui.components.applyAmountKey
import com.example.money.ui.components.hideAmountKeypad
import com.example.money.ui.theme.MoneySpacing
import com.example.money.ui.theme.MoneyTypeScale
import com.example.money.ui.util.Formatters
import com.example.money.ui.util.InputValidators
import com.example.money.ui.util.vibrateLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtPaymentDialog(
    debtor: Debtor,
    @Suppress("UNUSED_PARAMETER") availableBalance: Long,
    initialAmountCents: Long = 0L,
    hideAmounts: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (amountCents: Long, affectsBalance: Boolean) -> Unit,
    onOverpayment: (enteredCents: Long) -> Unit = {},
) {
    var amountText by remember(debtor.id, initialAmountCents) {
        mutableStateOf(
            if (initialAmountCents > 0L) {
                MoneyMath.fromCents(initialAmountCents).let { amount ->
                    if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
                }
            } else {
                ""
            },
        )
    }
    var amountError by remember { mutableStateOf<String?>(null) }
    val paymentActionRes = when (debtor.debtType) {
        DebtType.CREDITOR -> R.string.action_add_payment
        DebtType.DEBTOR -> R.string.action_make_payment
    }

    val context = LocalContext.current
    val extraHintCents = DebtExtraPaymentEngine.SUGGESTED_EXTRA_CENTS
    val extraImpact = remember(debtor.id, debtor.remainingAmountCents) {
        DebtExtraPaymentEngine.calculateImpact(debtor, extraHintCents)
    }
    val keypadHidden = hideAmountKeypad(textFieldFocused = false)

    fun submit() {
        amountError = InputValidators.validateAmount(amountText)?.let(context::getString)
        if (amountError != null) return
        val amountCents = InputValidators.parseAmount(amountText) ?: return
        if (amountCents > debtor.remainingAmountCents) {
            onOverpayment(amountCents)
            return
        }
        onConfirm(amountCents, debtor.debtType == DebtType.CREDITOR)
    }

    MoneyFormSheet(
        title = stringResource(R.string.debt_payment_dialog_title),
        onDismiss = onDismiss,
        confirmLabel = stringResource(paymentActionRes),
        onConfirm = ::submit,
    ) {
        Text(
            text = stringResource(
                R.string.debt_payment_remaining,
                Formatters.currencyFromCents(debtor.remainingAmountCents, debtor.currency, hide = hideAmounts),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (amountText.isBlank()) "0" else amountText,
            style = MoneyTypeScale.amountInput,
            color = if (amountError != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        amountError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (debtor.debtType == DebtType.DEBTOR && extraImpact.hint.isNotBlank()) {
            Text(
                text = extraImpact.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
        ) {
            AssistChip(
                onClick = {
                    vibrateLight(context)
                    amountText = MoneyMath.fromCents(debtor.remainingAmountCents).let { amount ->
                        if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
                    }
                    amountError = null
                },
                label = {
                    Text(
                        stringResource(R.string.debt_payment_max) + " · " +
                            Formatters.currencyFromCents(
                                debtor.remainingAmountCents,
                                debtor.currency,
                                hide = hideAmounts,
                            ),
                    )
                },
                modifier = Modifier.heightIn(min = MoneySpacing.minTouchTarget),
            )
        }
        if (!keypadHidden) {
            AmountKeypad(
                onKey = { key ->
                    amountText = applyAmountKey(amountText, key)
                    amountError = null
                },
            )
        }
    }
}
