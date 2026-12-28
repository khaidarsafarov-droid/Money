package com.example.money.ui.home

import com.example.money.domain.model.DebtType
import com.example.money.domain.util.Formatters
import com.example.money.ui.components.HistoryTransactionKind

internal data class HistoryAmountPresentation(
    val text: String?,
    val kind: HistoryTransactionKind,
)

internal fun historyDebtAmountCents(remainingCents: Long, targetCents: Long, paid: Boolean): Long =
    if (paid) targetCents else remainingCents

internal fun signedHistoryAmount(
    formatted: String,
    sign: Char?,
    hidden: Boolean,
): String {
    if (hidden || sign == null || formatted.isBlank()) return formatted
    return "$sign$formatted"
}

internal fun historyPaymentSign(debtType: DebtType): Char =
    if (debtType == DebtType.CREDITOR) '+' else '−'

internal fun historyEventAmount(
    event: AppHistoryEvent,
    hideAmounts: Boolean,
): HistoryAmountPresentation = when (event) {
    is AppHistoryEvent.TransferEvent -> HistoryAmountPresentation(
        text = signedHistoryAmount(
            Formatters.currencyFromCents(event.transfer.amountCents, hide = hideAmounts),
            sign = '+',
            hidden = hideAmounts,
        ),
        kind = HistoryTransactionKind.TRANSFER,
    )
    is AppHistoryEvent.ExpenseEvent -> HistoryAmountPresentation(
        text = signedHistoryAmount(
            Formatters.currencyFromCents(event.expense.amountCents, hide = hideAmounts),
            sign = '−',
            hidden = hideAmounts,
        ),
        kind = HistoryTransactionKind.EXPENSE,
    )
    is AppHistoryEvent.DebtPaymentEvent -> {
        val code = event.payment.currency.ifBlank { event.debtor.currency }
        HistoryAmountPresentation(
            text = signedHistoryAmount(
                Formatters.currencyFromCents(event.payment.amountCents, code, hide = hideAmounts),
                sign = historyPaymentSign(event.debtor.debtType),
                hidden = hideAmounts,
            ),
            kind = HistoryTransactionKind.PAYMENT,
        )
    }
    is AppHistoryEvent.DebtOpenedEvent -> HistoryAmountPresentation(
        text = Formatters.currencyFromCents(
            historyDebtAmountCents(
                remainingCents = event.debtor.remainingAmountCents,
                targetCents = event.debtor.targetAmountCents,
                paid = event.debtor.isPaid,
            ),
            event.debtor.currency,
            hide = hideAmounts,
        ),
        kind = if (event.debtor.debtType == DebtType.DEBTOR) {
            HistoryTransactionKind.DEBT_BORROWED
        } else {
            HistoryTransactionKind.DEBT
        },
    )
    is AppHistoryEvent.GoalNoteEvent -> HistoryAmountPresentation(
        text = null,
        kind = HistoryTransactionKind.GOAL,
    )
    is AppHistoryEvent.GoalRecordEvent -> HistoryAmountPresentation(
        text = Formatters.currencyFromCents(
            event.goal.currentAmountCents,
            event.goal.currency,
            hide = hideAmounts,
        ),
        kind = HistoryTransactionKind.GOAL,
    )
}
