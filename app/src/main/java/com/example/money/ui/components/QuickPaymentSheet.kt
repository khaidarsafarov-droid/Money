package com.example.money.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.motion.MoneyModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.domain.premium.AccessDecision
import com.example.money.domain.premium.OfflineFx
import com.example.money.domain.premium.OfflineFxRates
import com.example.money.ui.premium.LocalOpenPaywall
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.util.PaymentQuickAmounts
import com.example.money.settings.CurrencyRegion
import com.example.money.ui.components.DialogImeEffect
import com.example.money.ui.motion.moneyValidationShake
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.InputValidators
import com.example.money.ui.util.vibrateLight

private val QUICK_AMOUNT_CENTS = longArrayOf(5_000L, 10_000L, 50_000L)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickPaymentSheet(
    remainingCents: Long,
    currencyRegion: CurrencyRegion,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    debtCurrency: String = currencyRegion.currencyCode,
) {
    val app = LocalContext.current.applicationContext as com.example.money.MoneyApplication
    var payCurrency by remember { mutableStateOf(debtCurrency) }
    val usdRate by app.preferencesStore.usdToTjsRate.collectAsStateWithLifecycle(10.80)
    val rubRate by app.preferencesStore.rubToTjsRate.collectAsStateWithLifecycle(0.12)
    val openPaywall = LocalOpenPaywall.current
    val scope = rememberCoroutineScope()
    var amountText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    val amountRequired = stringResource(R.string.error_amount_required)
    val amountPositive = stringResource(R.string.error_amount_positive)
    val exceedsRemaining = stringResource(R.string.error_payment_exceeds_remaining)
    val context = LocalContext.current

    val shake = com.example.money.ui.motion.rememberValidationShake()
    val haptic = com.example.money.ui.util.rememberMoneyHaptic()
    fun submit() {
        val validation = InputValidators.validateAmount(amountText)
        if (validation != null) {
            errorText = if (validation == R.string.error_amount_required) amountRequired else amountPositive
            shake.shake()
            return
        }
        val entered = InputValidators.parseAmount(amountText) ?: return
        val cents = if (payCurrency.equals(debtCurrency, ignoreCase = true)) {
            entered
        } else {
            OfflineFx.convert(
                amountCents = entered,
                fromCurrency = payCurrency,
                toCurrency = debtCurrency,
                rates = OfflineFxRates(usdToTjs = usdRate, rubToTjs = rubRate),
            )
        }
        if (cents > remainingCents) {
            errorText = exceedsRemaining
            shake.shake()
            return
        }
        haptic(com.example.money.ui.util.MoneyHaptic.Confirm)
        onSave(cents)
    }

    MoneyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { BottomSheetDefaults.windowInsets },
    ) {
        DialogImeEffect()
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.quick_payment_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(
                            R.string.debt_payment_remaining,
                            Formatters.currencyFromCents(remainingCents, currencyRegion),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(debtCurrency, "TJS", "USD", "RUB").distinct().forEach { code ->
                            AssistChip(
                                onClick = {
                                    if (code.equals(debtCurrency, true)) {
                                        payCurrency = code
                                    } else {
                                        scope.launch {
                                            val decision = app.container.premiumFeatureGate.canUseMultiCurrency()
                                            if (decision is AccessDecision.RequiresPremium) {
                                                openPaywall(decision.source)
                                            } else {
                                                payCurrency = code
                                            }
                                        }
                                    }
                                },
                                label = { Text(code) },
                            )
                        }
                    }
                    MoneyTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            errorText = null
                        },
                        modifier = Modifier.moneyValidationShake(shake.trigger),
                        label = stringResource(R.string.debt_payment_amount_label),
                        isError = errorText != null,
                        supportingText = errorText,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        focusRequester = focusRequester,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (remainingCents > 0L) {
                            AssistChip(
                                onClick = {
                                    vibrateLight(context)
                                    amountText = centsToInput(remainingCents)
                                    errorText = null
                                },
                                label = { Text(stringResource(R.string.quick_payment_remainder)) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                            AssistChip(
                                onClick = {
                                    vibrateLight(context)
                                    amountText = centsToInput(
                                        PaymentQuickAmounts.percentOfRemaining(remainingCents, 50),
                                    )
                                    errorText = null
                                },
                                label = { Text(stringResource(R.string.quick_payment_half)) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                        QUICK_AMOUNT_CENTS.forEach { cents ->
                            if (cents < remainingCents) {
                                AssistChip(
                                    onClick = {
                                        vibrateLight(context)
                                        amountText = centsToInput(cents)
                                        errorText = null
                                    },
                                    label = { Text(Formatters.currencyFromCents(cents, currencyRegion)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
                MoneyButton(
                    text = stringResource(R.string.action_save),
                    onClick = ::submit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

internal fun centsToInput(cents: Long): String {
    val major = cents / 100
    val fraction = kotlin.math.abs(cents % 100)
    return if (fraction == 0L) major.toString() else "$major.${fraction.toString().padStart(2, '0')}"
}
