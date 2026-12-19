package com.example.money.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.money.domain.model.Debtor
import com.example.money.ui.debtors.DebtHistorySheet
import com.example.money.ui.motion.LocalMoneyVisibility
import com.example.money.ui.theme.MoneyMotion

@Composable
internal fun HomeMotionOverlay(
    historyDebtorState: MutableState<Debtor?>,
    allDebtors: List<Debtor>,
    hideAmounts: Boolean,
    onAddAdvance: (Debtor, Long, Long, String) -> Unit,
    onAddPayment: (Debtor, Long, Long) -> Unit,
    onRemind: (Debtor) -> Unit = {},
    onEditDebtor: (Debtor) -> Unit = {},
    onDeleteDebtor: (Debtor) -> Unit = {},
    onCalendar: (Debtor) -> Unit = {},
    onViewContactHistory: (Debtor) -> Unit = {},
    onUpdatePayment: (Debtor, Long, Long, Long) -> Unit = { _, _, _, _ -> },
    onDeletePayment: (Debtor, Long) -> Unit = { _, _ -> },
    onUpdateAdvance: (Debtor, Long, Long, Long, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteAdvance: (Debtor, Long) -> Unit = { _, _ -> },
) {
    val selected = historyDebtorState.value
    var lastDebt by remember { mutableStateOf(selected) }
    if (selected != null) lastDebt = selected
    AnimatedVisibility(
        visible = selected != null,
        enter = EnterTransition.None,
        exit = fadeOut(tween(MoneyMotion.fadeOut)),
    ) {
        CompositionLocalProvider(LocalMoneyVisibility provides this) {
            val debtor = lastDebt ?: return@CompositionLocalProvider
            val current = allDebtors.find { it.id == debtor.id } ?: debtor
            DebtHistorySheet(
                debtor = current,
                allDebtors = allDebtors,
                hideAmounts = hideAmounts,
                onDismiss = { historyDebtorState.value = null },
                onAddAdvance = { amountCents, givenAt, note ->
                    onAddAdvance(current, amountCents, givenAt, note)
                },
                onAddPayment = { amountCents, paidAt ->
                    onAddPayment(current, amountCents, paidAt)
                },
                onRemind = { onRemind(current) },
                onEditDebtor = { onEditDebtor(current) },
                onDeleteDebtor = { onDeleteDebtor(current) },
                onCalendar = { onCalendar(current) },
                onViewContactHistory = current.contactLookupKey?.let { { onViewContactHistory(current) } },
                onUpdatePayment = { paymentId, amountCents, paidAt ->
                    onUpdatePayment(current, paymentId, amountCents, paidAt)
                },
                onDeletePayment = { paymentId -> onDeletePayment(current, paymentId) },
                onUpdateAdvance = { advanceId, amountCents, givenAt, note ->
                    onUpdateAdvance(current, advanceId, amountCents, givenAt, note)
                },
                onDeleteAdvance = { advanceId -> onDeleteAdvance(current, advanceId) },
                inWindow = true,
            )
        }
    }
}
