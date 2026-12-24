package com.example.money.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.DebtPayment
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.Expense
import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.model.Transfer
import com.example.money.ui.components.HistoryTransactionRow
import com.example.money.ui.components.MoneyEmptyState
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled
import com.example.money.ui.util.localizedCategoryLabel
import com.example.money.domain.util.Formatters

/**
 * One line in the read-only history. Money rows and goal notes use [sortAt]
 * from the record date.
 */
internal sealed class AppHistoryEvent {
    abstract val sortAt: Long
    abstract val key: String

    data class TransferEvent(val transfer: Transfer) : AppHistoryEvent() {
        override val sortAt: Long = transfer.date
        override val key: String = "t-${transfer.syncId.ifBlank { "id-${transfer.id}" }}"
    }

    data class ExpenseEvent(val expense: Expense) : AppHistoryEvent() {
        override val sortAt: Long = expense.date
        override val key: String = "e-${expense.syncId.ifBlank { "id-${expense.id}" }}"
    }

    data class DebtPaymentEvent(val debtor: Debtor, val payment: DebtPayment) : AppHistoryEvent() {
        override val sortAt: Long = payment.paidAt
        override val key: String = "p-${payment.id}"
    }

    data class GoalNoteEvent(val goalName: String, val action: GoalAction) : AppHistoryEvent() {
        override val sortAt: Long = action.occurredAt
        override val key: String = "n-${action.id}"
    }

    data class DebtOpenedEvent(val debtor: Debtor) : AppHistoryEvent() {
        override val sortAt: Long = debtor.dateGiven
        override val key: String = "d-${debtor.syncId.ifBlank { "id-${debtor.id}" }}"
    }

    data class GoalRecordEvent(val goal: SavingsGoal) : AppHistoryEvent() {
        override val sortAt: Long = goal.updatedAt
        override val key: String = "g-${goal.syncId.ifBlank { "id-${goal.id}" }}"
    }
}

internal fun buildAppHistory(
    transfers: List<Transfer>,
    expenses: List<Expense>,
    debtors: List<Debtor>,
    goals: List<SavingsGoal>,
    goalActions: List<GoalAction>,
): List<AppHistoryEvent> {
    val linkedPaymentIds = buildSet {
        transfers.mapNotNull { it.debtPaymentId }.forEach { add(it) }
        expenses.mapNotNull { it.debtPaymentId }.forEach { add(it) }
    }
    return buildList {
        transfers.forEach { add(AppHistoryEvent.TransferEvent(it)) }
        expenses.forEach { add(AppHistoryEvent.ExpenseEvent(it)) }
        debtors.forEach { debtor ->
            add(AppHistoryEvent.DebtOpenedEvent(debtor))
            debtor.paymentHistory.forEach { payment ->
                if (payment.id !in linkedPaymentIds) {
                    add(AppHistoryEvent.DebtPaymentEvent(debtor, payment))
                }
            }
        }
        goals.forEach { add(AppHistoryEvent.GoalRecordEvent(it)) }
        goalActions.forEach { action ->
            val goalName = goals.find { it.id == action.goalId }?.name.orEmpty()
            add(AppHistoryEvent.GoalNoteEvent(goalName, action))
        }
    }.sortedByDescending { it.sortAt }
}

fun LazyListScope.homeOperationsSection(
    transfers: List<Transfer>,
    expenses: List<Expense>,
    goals: List<SavingsGoal>,
    debtors: List<Debtor> = emptyList(),
    goalActions: List<GoalAction> = emptyList(),
    hideAmounts: Boolean = false,
    limit: Int? = null,
    onOpenAll: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
) {
    val allOperations = buildAppHistory(
        transfers = transfers,
        expenses = expenses,
        debtors = debtors,
        goals = goals,
        goalActions = goalActions,
    )
    val operations = if (limit != null) allOperations.take(limit) else allOperations
    val canOpenAll = onOpenAll != null && (limit == null || allOperations.size > limit)
    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (canOpenAll) {
                TextButton(onClick = onOpenAll) {
                    Text(text = stringResource(R.string.action_see_all_arrow))
                }
            }
        }
    }
    if (operations.isEmpty()) {
        item {
            MoneyEmptyState(
                title = stringResource(R.string.empty_budget),
                hint = stringResource(R.string.empty_history_hint),
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                actionLabel = if (onAdd != null) stringResource(R.string.action_add) else null,
                onAction = onAdd,
            )
        }
    } else {
        items(operations, key = { it.key }, contentType = { "operation" }) { event ->
            val motion = systemMotionEnabled(LocalContext.current)
            HistoryRow(
                event = event,
                goals = goals,
                hideAmounts = hideAmounts,
                modifier = Modifier.animateItem(
                    fadeInSpec = MoneyMotion.spec(motion),
                    placementSpec = MoneyMotion.springSpec(motion),
                    fadeOutSpec = MoneyMotion.spec(motion),
                ),
            )
        }
    }
}

@Composable
internal fun historyEventTitle(event: AppHistoryEvent): String = when (event) {
    is AppHistoryEvent.TransferEvent -> {
        val goalName = event.transfer.note.takeIf { it.isNotBlank() }
        goalName ?: stringResource(R.string.operation_deposit)
    }
    is AppHistoryEvent.ExpenseEvent -> localizedCategoryLabel(event.expense.category)
    is AppHistoryEvent.DebtPaymentEvent -> event.debtor.name
    is AppHistoryEvent.GoalNoteEvent -> event.action.title.ifBlank { event.goalName }
    is AppHistoryEvent.DebtOpenedEvent -> event.debtor.name
    is AppHistoryEvent.GoalRecordEvent -> event.goal.name
}

@Composable
internal fun historyEventSubtitle(event: AppHistoryEvent, goals: List<SavingsGoal>): String = when (event) {
    is AppHistoryEvent.TransferEvent -> {
        val transfer = event.transfer
        val goalName = transfer.goalId?.let { goalId -> goals.find { it.id == goalId }?.name }
        val type = if (goalName != null) {
            stringResource(R.string.operation_goal_transfer, goalName)
        } else {
            stringResource(R.string.operation_deposit)
        }
        buildString {
            append(type)
            append(" · ")
            append(Formatters.shortDate(transfer.date))
            if (!transfer.isConfirmed) append(stringResource(R.string.operation_pending_suffix))
        }
    }
    is AppHistoryEvent.ExpenseEvent -> {
        val expense = event.expense
        buildString {
            append(stringResource(R.string.operation_expense))
            append(" · ")
            append(Formatters.shortDate(expense.date))
            if (!expense.isConfirmed) append(stringResource(R.string.operation_pending_suffix))
        }
    }
    is AppHistoryEvent.DebtPaymentEvent ->
        stringResource(R.string.history_debt_payment, Formatters.shortDate(event.payment.paidAt))
    is AppHistoryEvent.GoalNoteEvent ->
        stringResource(R.string.history_goal_note, Formatters.shortDate(event.action.occurredAt))
    is AppHistoryEvent.DebtOpenedEvent ->
        stringResource(R.string.history_debt_opened, Formatters.shortDate(event.debtor.dateGiven))
    is AppHistoryEvent.GoalRecordEvent ->
        stringResource(R.string.history_goal_record, Formatters.shortDate(event.goal.updatedAt))
}

@Composable
private fun HistoryRow(
    event: AppHistoryEvent,
    goals: List<SavingsGoal>,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
) {
    val amount = historyEventAmount(event, hideAmounts)
    HistoryTransactionRow(
        title = historyEventTitle(event),
        subtitle = historyEventSubtitle(event, goals),
        amount = amount.text,
        kind = amount.kind,
        modifier = modifier,
    )
}
