package com.example.money.ui.debtors

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.money.R
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtExtraPaymentEngine
import com.example.money.domain.util.MoneyMath
import com.example.money.ui.components.AmountKeypad
import com.example.money.ui.components.AmountValue
import com.example.money.ui.components.MoneyFormSheet
import com.example.money.ui.components.PaymentQuickAmountRow
import com.example.money.ui.components.applyAmountKey
import com.example.money.ui.components.hideAmountKeypad
import com.example.money.ui.motion.rememberValidationShake
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.InputValidators
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic
import com.example.money.ui.util.rememberMoneyTextHandleHaptic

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
    val shake = rememberValidationShake()
    val haptic = rememberMoneyHaptic()
    val textHandleHaptic = rememberMoneyTextHandleHaptic()
    val paymentActionRes = when (debtor.debtType) {
        DebtType.CREDITOR -> R.string.action_add_payment
        DebtType.DEBTOR -> R.string.action_make_payment
    }

    val context = LocalContext.current
    val exceedsRemaining = stringResource(R.string.error_payment_exceeds_remaining)
    val extraHintCents = DebtExtraPaymentEngine.SUGGESTED_EXTRA_CENTS
    val extraImpact = remember(debtor.id, debtor.remainingAmountCents) {
        DebtExtraPaymentEngine.calculateImpact(debtor, extraHintCents)
    }
    val keypadHidden = hideAmountKeypad(textFieldFocused = false)

    fun submit() {
        amountError = InputValidators.validateAmount(amountText)?.let(context::getString)
        if (amountError != null) {
            shake.shake()
            return
        }
        val amountCents = InputValidators.parseAmount(amountText) ?: return
        if (amountCents > debtor.remainingAmountCents) {
            amountError = exceedsRemaining
            shake.shake()
            return
        }
        haptic(MoneyHaptic.Confirm)
        textHandleHaptic()
        onConfirm(amountCents, debtor.debtType == DebtType.CREDITOR)
    }

    MoneyFormSheet(
        title = stringResource(R.string.debt_payment_dialog_title),
        onDismiss = onDismiss,
        confirmLabel = stringResource(paymentActionRes),
        shakeTrigger = shake.trigger,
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
        AmountValue(
            amountText = amountText,
            isError = amountError != null,
            color = MaterialTheme.colorScheme.onSurface,
            contentDescription = stringResource(R.string.debt_payment_amount_label),
        )
        amountError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (debtor.debtType == DebtType.DEBTOR && debtor.remainingAmountCents > 0L) {
            val extraLabel = Formatters.currencyFromCents(extraHintCents, debtor.currency, hide = hideAmounts)
            val extraHintText = when {
                extraImpact.daysSaved <= 0 -> stringResource(R.string.debt_extra_hint_base, extraLabel)
                extraImpact.interestSavedCents > 0L -> stringResource(
                    R.string.debt_extra_hint_interest,
                    extraLabel,
                    Formatters.currencyFromCents(extraImpact.interestSavedCents, debtor.currency, hide = hideAmounts),
                    extraImpact.daysSaved,
                )
                else -> stringResource(R.string.debt_extra_hint_days, extraLabel, extraImpact.daysSaved)
            }
            Text(
                text = extraHintText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        PaymentQuickAmountRow(
            remainingCents = debtor.remainingAmountCents,
            currency = debtor.currency,
            hideAmounts = hideAmounts,
            onAmount = { amount ->
                amountText = amount
                amountError = null
            },
        )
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
