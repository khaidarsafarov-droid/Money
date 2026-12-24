package com.example.money.ui.debtors

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.StrokeCap
import com.example.money.ui.components.HistoryTransactionKind
import com.example.money.ui.components.HistoryTransactionRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import com.example.money.ui.components.MoneyTooltipBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.motion.MoneyModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.ui.motion.MoneyInWindowSheet
import com.example.money.ui.motion.MotionGlyph
import com.example.money.ui.motion.MotionGlyphIcon
import com.example.money.ui.motion.debtCardSharedKey
import com.example.money.ui.motion.moneySharedBounds
import com.example.money.ui.motion.moneySheetMotion
import com.example.money.ui.motion.moneyValidationShake
import com.example.money.ui.motion.rememberValidationShake
import com.example.money.ui.theme.LocalMoneyExtraColors
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.moneyHaptic
import com.example.money.ui.util.rememberMoneyTextHandleHaptic
import com.example.money.ui.util.systemMotionEnabled
import com.example.money.R
import com.example.money.data.sync.DebtAdvanceIds
import com.example.money.domain.model.DebtAdvance
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.export.DebtHistoryShare
import com.example.money.ui.components.AmountKeypad
import com.example.money.ui.components.AmountValue
import com.example.money.ui.components.DatePickerField
import com.example.money.ui.components.PaymentQuickAmountRow
import com.example.money.ui.components.formatAmountInput
import com.example.money.ui.components.applyAmountKey
import com.example.money.domain.util.Formatters
import com.example.money.ui.components.DialogImeEffect
import com.example.money.ui.components.hideAmountKeypad
import com.example.money.ui.components.imeTextField
import com.example.money.ui.components.rememberTextFocus
import com.example.money.ui.util.InputValidators
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtHistorySheet(
    debtor: Debtor,
    hideAmounts: Boolean,
    onDismiss: () -> Unit,
    onAddAdvance: (amountCents: Long, givenAt: Long, note: String) -> Unit,
    onAddPayment: (amountCents: Long, paidAt: Long) -> Unit,
    inWindow: Boolean = false,
    allDebtors: List<Debtor> = emptyList(),
    onRemind: (() -> Unit)? = null,
    onEditDebtor: (() -> Unit)? = null,
    onDeleteDebtor: (() -> Unit)? = null,
    onCalendar: (() -> Unit)? = null,
    onViewContactHistory: (() -> Unit)? = null,
    onUpdatePayment: (paymentId: Long, amountCents: Long, paidAt: Long) -> Unit = { _, _, _ -> },
    onDeletePayment: (paymentId: Long) -> Unit = {},
    onUpdateAdvance: (advanceId: Long, amountCents: Long, givenAt: Long, note: String) -> Unit = { _, _, _, _ -> },
    onDeleteAdvance: (advanceId: Long) -> Unit = {},
) {
    var form by remember(debtor.id) { mutableStateOf<HistoryForm>(HistoryForm.None) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val openPaywall = com.example.money.ui.premium.LocalOpenPaywall.current
    val entries = remember(debtor.id, debtor.advances, debtor.paymentHistory, debtor.targetAmountCents, debtor.dateGiven) {
        historyEntries(debtor)
    }

    val context = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    val textHandleHaptic = rememberMoneyTextHandleHaptic()
    val motionEnabled = systemMotionEnabled(context)
    val returned = (debtor.targetAmountCents - debtor.remainingAmountCents).coerceAtLeast(0L)
    val progress = if (debtor.targetAmountCents <= 0L) {
        0f
    } else {
        returned.toFloat() / debtor.targetAmountCents.toFloat()
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val body: @Composable () -> Unit = {
        if (!inWindow) DialogImeEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .fillMaxHeight(if (inWindow) 1f else 0.96f)
                .then(if (inWindow) Modifier.statusBarsPadding() else Modifier)
                .then(if (inWindow) Modifier else Modifier.moneySheetMotion(onDismiss)),
        ) {
        if (inWindow) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                BottomSheetDefaults.DragHandle()
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = debtor.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            }
            Text(
                text = stringResource(debtHistoryStatusLabelRes(debtor.debtType)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = Formatters.currencyFromCents(debtor.remainingAmountCents, debtor.currency, hide = hideAmounts),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                color = if (debtHistoryRemainingIsError(debtor.debtType, debtor.dueStatus())) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.moneySharedBounds(debtCardSharedKey(debtor.id)),
            )
            var totalsOpen by remember(debtor.id) { mutableStateOf(false) }
            FilterChip(
                selected = totalsOpen,
                onClick = { totalsOpen = !totalsOpen },
                label = {
                    Text(
                        stringResource(
                            R.string.debt_history_totals_chip,
                            Formatters.currencyFromCents(debtor.targetAmountCents, debtor.currency, hide = hideAmounts),
                            Formatters.currencyFromCents(returned, debtor.currency, hide = hideAmounts),
                        ) + if (totalsOpen) " ▴" else " ▾",
                    )
                },
            )
            val progressLabel = stringResource(R.string.debt_history_repayment_progress)
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .semantics { contentDescription = progressLabel },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            DebtHistoryActionRow(
                debtor = debtor,
                onPayment = { form = HistoryForm.Payment },
                onRemind = onRemind,
                onSharePdf = {
                    scope.launch {
                        com.example.money.ui.premium.sharePdfHistoryGated(
                            context = context,
                            allDebts = allDebtors.ifEmpty { listOf(debtor) },
                            selected = debtor,
                            onPaywall = openPaywall,
                        )
                    }
                },
                onEdit = onEditDebtor,
                onCalendar = onCalendar,
                onViewContactHistory = onViewContactHistory,
                onDelete = onDeleteDebtor,
            )
            androidx.compose.material3.TextButton(
                onClick = {
                    scope.launch {
                        com.example.money.ui.premium.shareReceiptGated(context, debtor, openPaywall)
                    }
                },
            ) {
                Text(stringResource(R.string.receipt_share_title))
            }
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.debt_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val ordered = entries.sortedByDescending { it.at }
                var previousMonth = ""
                ordered.forEach { entry ->
                    val month = Formatters.monthYear(entry.at)
                    if (month != previousMonth) {
                        Text(
                            text = month,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        previousMonth = month
                    }
                    HistoryRow(
                        entry = entry,
                        currency = debtor.currency,
                        hideAmounts = hideAmounts,
                        onClick = {
                            form = when (entry.kind) {
                                DebtHistoryKind.Payment -> HistoryForm.EditPayment(entry)
                                DebtHistoryKind.Advance -> if (entry.id > 0L) {
                                    HistoryForm.EditAdvance(entry)
                                } else {
                                    HistoryForm.None
                                }
                            }
                        },
                    )
                }
            }
        }
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
            ) {
            AnimatedContent(
                targetState = form,
                transitionSpec = {
                    if (!motionEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        fadeIn(
                            tween(MoneyMotion.fadeIn, easing = MoneyMotion.emphasizedDecelerate),
                        ) togetherWith fadeOut(
                            tween(MoneyMotion.fadeOut, easing = MoneyMotion.emphasizedAccelerate),
                        )
                    }
                },
                label = "debtHistoryForm",
            ) { current ->
                when (current) {
                    HistoryForm.Advance -> AdvanceForm(
                        onCancel = { form = HistoryForm.None },
                        onSave = { amountCents, givenAt, note ->
                            view.moneyHaptic(MoneyHaptic.Confirm)
                            onAddAdvance(amountCents, givenAt, note)
                            form = HistoryForm.None
                        },
                    )
                    HistoryForm.Payment -> PaymentForm(
                        remainingCents = debtor.remainingAmountCents,
                        currency = debtor.currency,
                        hideAmounts = hideAmounts,
                        onCancel = { form = HistoryForm.None },
                        onSave = { amountCents, paidAt ->
                            view.moneyHaptic(MoneyHaptic.Confirm)
                            textHandleHaptic()
                            onAddPayment(amountCents, paidAt)
                            form = HistoryForm.None
                        },
                    )
                    is HistoryForm.EditPayment -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.debt_history_edit_payment),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            PaymentForm(
                                remainingCents = debtor.remainingAmountCents + current.entry.amountCents,
                                currency = debtor.currency,
                                hideAmounts = hideAmounts,
                                initialAmountCents = current.entry.amountCents,
                                initialPaidAt = current.entry.at,
                                onCancel = { form = HistoryForm.None },
                                onDelete = {
                                    onDeletePayment(current.entry.id)
                                    form = HistoryForm.None
                                },
                                onSave = { amountCents, paidAt ->
                                    view.moneyHaptic(MoneyHaptic.Confirm)
                                    onUpdatePayment(current.entry.id, amountCents, paidAt)
                                    form = HistoryForm.None
                                },
                            )
                        }
                    }
                    is HistoryForm.EditAdvance -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.debt_history_edit_advance),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            AdvanceForm(
                                initialAmountCents = current.entry.amountCents,
                                initialGivenAt = current.entry.at,
                                initialNote = current.entry.note,
                                onCancel = { form = HistoryForm.None },
                                onDelete = {
                                    onDeleteAdvance(current.entry.id)
                                    form = HistoryForm.None
                                },
                                onSave = { amountCents, givenAt, note ->
                                    view.moneyHaptic(MoneyHaptic.Confirm)
                                    onUpdateAdvance(current.entry.id, amountCents, givenAt, note)
                                    form = HistoryForm.None
                                },
                            )
                        }
                    }
                    HistoryForm.None -> FilledTonalButton(
                        onClick = { form = HistoryForm.Advance },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.debt_history_add_to_debt))
                    }
                }
            }
            }
        }
    }
    if (inWindow) {
        MoneyInWindowSheet(onDismiss = onDismiss) { body() }
    } else {
        MoneyModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            contentWindowInsets = { BottomSheetDefaults.windowInsets },
        ) { body() }
    }
}

@Composable
private fun HistoryRow(
    entry: DebtHistoryEntry,
    currency: String,
    hideAmounts: Boolean,
    onClick: () -> Unit = {},
) {
    val took = entry.kind == DebtHistoryKind.Advance
    val extra = LocalMoneyExtraColors.current
    val formatted = Formatters.currencyFromCents(entry.amountCents, currency, hide = hideAmounts)
    val signed = signedHistoryAmount(formatted, took = took, hidden = hideAmounts)
    val title = stringResource(if (took) R.string.debt_history_took else R.string.debt_history_returned)
    val date = Formatters.dueDateCompact(entry.at)
    HistoryTransactionRow(
        title = title,
        subtitle = historyOperationSubtitle(date, entry.note),
        amount = signed,
        kind = if (took) HistoryTransactionKind.DEBT else HistoryTransactionKind.PAYMENT,
        onClick = onClick,
        amountColor = if (took) {
            MaterialTheme.colorScheme.onSurface
        } else {
            extra.positive
        },
        horizontalPadding = 0.dp,
    )
}

internal fun signedHistoryAmount(formatted: String, took: Boolean, hidden: Boolean): String {
    if (hidden) return formatted
    return if (took) "+$formatted" else "−$formatted"
}

internal fun historyOperationSubtitle(date: String, note: String): String {
    val trimmed = note.trim()
    return if (trimmed.isEmpty()) date else "$date · $trimmed"
}

internal fun debtHistoryStatusLabelRes(debtType: DebtType): Int =
    if (debtType == DebtType.DEBTOR) R.string.debt_tab_i_owe else R.string.debt_tab_owes_me

internal fun debtHistoryRemainingIsError(debtType: DebtType, dueStatus: DebtDueStatus): Boolean =
    dueStatus == DebtDueStatus.OVERDUE || debtType == DebtType.DEBTOR

private sealed class HistoryForm {
    data object None : HistoryForm()
    data object Advance : HistoryForm()
    data object Payment : HistoryForm()
    data class EditPayment(val entry: DebtHistoryEntry) : HistoryForm()
    data class EditAdvance(val entry: DebtHistoryEntry) : HistoryForm()
}

@Composable
private fun HistoryActions(
    onTook: () -> Unit,
    onReturned: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tookFill = historyTookFill(isSystemInDarkTheme())
    val tookContainer = if (tookFill == HistoryTookFill.ErrorContainer) scheme.errorContainer else scheme.error
    val tookContent = if (tookFill == HistoryTookFill.ErrorContainer) scheme.onErrorContainer else scheme.onError
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onTook,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = tookContainer,
                contentColor = tookContent,
            ),
        ) {
            MotionGlyphIcon(MotionGlyph.Took, tint = tookContent)
            Text(stringResource(R.string.debt_history_took))
        }
        Button(
            onClick = onReturned,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
        ) {
            MotionGlyphIcon(MotionGlyph.Returned, tint = scheme.onPrimary)
            Text(stringResource(R.string.debt_history_returned))
        }
    }
}

@Composable
private fun AdvanceForm(
    onCancel: () -> Unit,
    onSave: (amountCents: Long, givenAt: Long, note: String) -> Unit,
    initialAmountCents: Long = 0L,
    initialGivenAt: Long = System.currentTimeMillis(),
    initialNote: String = "",
    onDelete: (() -> Unit)? = null,
) {
    var amountText by remember { mutableStateOf(if (initialAmountCents > 0L) formatAmountInput(initialAmountCents) else "") }
    var note by remember { mutableStateOf(initialNote) }
    var givenAt by remember { mutableLongStateOf(initialGivenAt) }
    var amountError by remember { mutableStateOf<String?>(null) }
    val noteFocus = rememberTextFocus()
    val positiveError = stringResource(R.string.error_amount_positive)
    val keypadHidden = hideAmountKeypad(noteFocus.focused)
    val view = androidx.compose.ui.platform.LocalView.current
    val shake = rememberValidationShake()

    Column(
        modifier = Modifier.moneyValidationShake(shake.trigger),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AmountValue(
            amountText = amountText,
            isError = amountError != null,
            color = MaterialTheme.colorScheme.onSurface,
            contentDescription = stringResource(R.string.debtor_amount_label),
        )
        amountError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (!keypadHidden) {
            AmountKeypad(onKey = { amountText = applyAmountKey(amountText, it); amountError = null })
        }
        DatePickerField(
            label = stringResource(R.string.debt_advance_date_label),
            selectedDateMillis = givenAt,
            onDateSelected = { givenAt = it },
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.debt_advance_note_label)) },
            modifier = Modifier
                .fillMaxWidth()
                .imeTextField(noteFocus),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.action_cancel))
            }
            if (onDelete != null) {
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            }
            var saved by remember { mutableStateOf(false) }
            Button(
                onClick = {
                    val cents = InputValidators.parseAmount(amountText)
                    if (cents == null || cents <= 0L) {
                        amountError = positiveError
                        shake.shake()
                    } else {
                        saved = true
                        view.moneyHaptic(MoneyHaptic.Confirm)
                        onSave(cents, givenAt, note.trim())
                    }
                },
            ) {
                if (saved) {
                    MotionGlyphIcon(MotionGlyph.Check, tint = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
private fun PaymentForm(
    remainingCents: Long,
    currency: String,
    hideAmounts: Boolean,
    onCancel: () -> Unit,
    onSave: (amountCents: Long, paidAt: Long) -> Unit,
    initialAmountCents: Long = 0L,
    initialPaidAt: Long = System.currentTimeMillis(),
    onDelete: (() -> Unit)? = null,
) {
    var amountText by remember { mutableStateOf(if (initialAmountCents > 0L) formatAmountInput(initialAmountCents) else "") }
    var paidAt by remember { mutableLongStateOf(initialPaidAt) }
    var amountError by remember { mutableStateOf<String?>(null) }
    val positiveError = stringResource(R.string.error_amount_positive)
    val exceedsError = stringResource(R.string.error_payment_exceeds_remaining)
    val view = androidx.compose.ui.platform.LocalView.current
    val shake = rememberValidationShake()

    Column(
        modifier = Modifier.moneyValidationShake(shake.trigger),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AmountValue(
            amountText = amountText,
            isError = amountError != null,
            color = MaterialTheme.colorScheme.onSurface,
            contentDescription = stringResource(R.string.debt_payment_amount_label),
        )
        amountError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        PaymentQuickAmountRow(
            remainingCents = remainingCents,
            currency = currency,
            hideAmounts = hideAmounts,
            onAmount = { amount ->
                amountText = amount
                amountError = null
            },
        )
        AmountKeypad(onKey = { key ->
            amountText = applyAmountKey(amountText, key)
            amountError = null
        })
        DatePickerField(
            label = stringResource(R.string.debt_advance_date_label),
            selectedDateMillis = paidAt,
            onDateSelected = { paidAt = it },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 56.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
            if (onDelete != null) {
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            }
            var saved by remember { mutableStateOf(false) }
            Button(
                onClick = {
                    val cents = InputValidators.parseAmount(amountText)
                    when {
                        cents == null || cents <= 0L -> {
                            amountError = positiveError
                            shake.shake()
                        }
                        cents > remainingCents -> {
                            amountError = exceedsError
                            shake.shake()
                        }
                        else -> {
                            saved = true
                            view.moneyHaptic(MoneyHaptic.Confirm)
                            onSave(cents, paidAt)
                        }
                    }
                },
                modifier = Modifier.heightIn(min = 56.dp),
            ) {
                if (saved) {
                    MotionGlyphIcon(MotionGlyph.Check, tint = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

private enum class DebtHistoryKind { Advance, Payment }

private data class DebtHistoryEntry(
    val id: Long,
    val at: Long,
    val amountCents: Long,
    val note: String,
    val kind: DebtHistoryKind,
)

private fun historyEntries(debtor: Debtor): List<DebtHistoryEntry> {
    val advances = debtor.advances.ifEmpty {
        listOf(
            DebtAdvance(
                syncId = DebtAdvanceIds.opening(debtor.syncId),
                debtorId = debtor.id,
                amountCents = debtor.targetAmountCents,
                currency = debtor.currency,
                givenAt = debtor.dateGiven,
                mode = debtor.mode,
            ),
        ).filter { it.amountCents > 0L }
    }
    val advanceRows = advances.map { advance ->
        DebtHistoryEntry(
            id = advance.id,
            at = advance.givenAt,
            amountCents = advance.amountCents,
            note = advance.note,
            kind = DebtHistoryKind.Advance,
        )
    }
    val paymentRows = debtor.paymentHistory.map { payment ->
        DebtHistoryEntry(
            id = payment.id,
            at = payment.paidAt,
            amountCents = payment.amountCents,
            note = "",
            kind = DebtHistoryKind.Payment,
        )
    }
    return (advanceRows + paymentRows).sortedBy { it.at }
}

@Composable
internal fun DebtHistoryActionRow(
    debtor: Debtor,
    onPayment: (() -> Unit)? = null,
    onRemind: (() -> Unit)?,
    onSharePdf: () -> Unit,
    onEdit: (() -> Unit)?,
    onCalendar: (() -> Unit)?,
    onViewContactHistory: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HistoryCircleAction(
            label = stringResource(R.string.qa_payment),
            tooltip = stringResource(R.string.debt_history_payment_tooltip),
            icon = Icons.Outlined.Payments,
            enabled = !debtor.isPaid,
            emphasized = true,
            onClick = { onPayment?.invoke() },
        )
        HistoryCircleAction(
            label = stringResource(R.string.action_remind),
            tooltip = stringResource(R.string.debt_history_remind_tooltip),
            icon = Icons.Outlined.Notifications,
            enabled = onRemind != null && !debtor.isPaid,
            onClick = { onRemind?.invoke() },
        )
        HistoryCircleAction(
            label = stringResource(R.string.debt_history_pdf),
            tooltip = stringResource(R.string.debt_history_pdf_tooltip),
            icon = Icons.Outlined.PictureAsPdf,
            enabled = true,
            onClick = onSharePdf,
        )
        HistoryCircleAction(
            label = stringResource(R.string.action_edit),
            tooltip = stringResource(R.string.debt_history_edit_tooltip),
            icon = Icons.Outlined.Edit,
            enabled = onEdit != null,
            onClick = { onEdit?.invoke() },
        )
    }
}

@Composable
private fun HistoryCircleAction(
    label: String,
    tooltip: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    emphasized: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MoneyTooltipBox(tooltip = tooltip) {
            FilledTonalIconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (emphasized) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    contentColor = if (emphasized) scheme.onPrimaryContainer else scheme.onSurface,
                    disabledContainerColor = scheme.surfaceContainerHigh.copy(alpha = 0.38f),
                    disabledContentColor = scheme.onSurface.copy(alpha = 0.38f),
                ),
            ) {
                Icon(icon, contentDescription = tooltip)
            }
        }
        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
