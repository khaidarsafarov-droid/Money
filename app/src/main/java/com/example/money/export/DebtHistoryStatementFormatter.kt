package com.example.money.export

import android.content.Context
import com.example.money.R
import com.example.money.domain.model.DebtHistoryEntryKind
import com.example.money.domain.model.DebtHistoryStatement
import com.example.money.domain.model.DebtType
import com.example.money.domain.util.Formatters

data class FormattedDebtHistoryRow(
    val date: String,
    val action: String,
    val amount: String,
    val remaining: String,
    val note: String,
)

data class FormattedDebtHistoryStatement(
    val appName: String,
    val title: String,
    val personLine: String,
    val dateLine: String,
    val summaryLines: List<String>,
    val privacyNote: String,
    val historyHeading: String,
    val columnDate: String,
    val columnAction: String,
    val columnAmount: String,
    val columnRemaining: String,
    val columnNote: String,
    val emptyHistory: String,
    val rows: List<FormattedDebtHistoryRow>,
    val pageLabelTemplate: String,
)

object DebtHistoryStatementFormatter {
    fun format(context: Context, statement: DebtHistoryStatement): FormattedDebtHistoryStatement {
        val summaryLines = buildList {
            if (statement.summaries.isEmpty()) {
                add(context.getString(R.string.debt_statement_empty_summary))
            }
            statement.summaries.forEach { summary ->
                if (statement.summaries.size > 1) {
                    add(context.getString(R.string.debt_statement_currency_heading, summary.currency))
                }
                if (summary.theyBorrowedCents > 0L || summary.theyOweMeRemainingCents > 0L) {
                    add(
                        context.getString(
                            R.string.debt_statement_they_borrowed,
                            money(summary.theyBorrowedCents, summary.currency),
                        ),
                    )
                    add(
                        context.getString(
                            R.string.debt_statement_they_repaid,
                            money(summary.theyRepaidCents, summary.currency),
                        ),
                    )
                    add(
                        context.getString(
                            R.string.debt_statement_they_owe,
                            statement.personName,
                            money(summary.theyOweMeRemainingCents, summary.currency),
                        ),
                    )
                }
                if (summary.iBorrowedCents > 0L || summary.iOweThemRemainingCents > 0L) {
                    add(
                        context.getString(
                            R.string.debt_statement_i_borrowed,
                            money(summary.iBorrowedCents, summary.currency),
                        ),
                    )
                    add(
                        context.getString(
                            R.string.debt_statement_i_repaid,
                            money(summary.iRepaidCents, summary.currency),
                        ),
                    )
                    add(
                        context.getString(
                            R.string.debt_statement_i_owe,
                            statement.personName,
                            money(summary.iOweThemRemainingCents, summary.currency),
                        ),
                    )
                }
                if (summary.hasBothDirections) {
                    val net = summary.netTheyOweMeCents
                    add(
                        when {
                            net > 0L -> context.getString(
                                R.string.debt_statement_net_they_owe,
                                statement.personName,
                                money(net, summary.currency),
                            )
                            net < 0L -> context.getString(
                                R.string.debt_statement_net_i_owe,
                                statement.personName,
                                money(-net, summary.currency),
                            )
                            else -> context.getString(R.string.debt_statement_net_settled)
                        },
                    )
                }
            }
        }

        val rows = statement.entries.map { entry ->
            FormattedDebtHistoryRow(
                date = Formatters.shortDate(entry.at),
                action = actionLabel(context, entry.kind, entry.debtType),
                amount = signedAmount(entry.kind, money(entry.amountCents, entry.currency)),
                remaining = remainingLabel(
                    context,
                    entry.runningTheyOweMeCents,
                    entry.runningIOweThemCents,
                    entry.currency,
                ),
                note = entry.note,
            )
        }

        return FormattedDebtHistoryStatement(
            appName = context.getString(R.string.app_name),
            title = context.getString(R.string.debt_statement_title),
            personLine = context.getString(R.string.debt_statement_person, statement.personName),
            dateLine = context.getString(
                R.string.debt_statement_date,
                Formatters.shortDate(statement.generatedAt),
            ),
            summaryLines = summaryLines,
            privacyNote = context.getString(R.string.debt_statement_privacy_note),
            historyHeading = context.getString(R.string.debt_statement_history_heading),
            columnDate = context.getString(R.string.debt_statement_col_date),
            columnAction = context.getString(R.string.debt_statement_col_action),
            columnAmount = context.getString(R.string.debt_statement_col_amount),
            columnRemaining = context.getString(R.string.debt_statement_col_remaining),
            columnNote = context.getString(R.string.debt_statement_col_note),
            emptyHistory = context.getString(R.string.debt_history_empty),
            rows = rows,
            pageLabelTemplate = context.getString(R.string.debt_statement_page),
        )
    }

    private fun actionLabel(
        context: Context,
        kind: DebtHistoryEntryKind,
        debtType: DebtType,
    ): String = when (debtType) {
        DebtType.CREDITOR -> when (kind) {
            DebtHistoryEntryKind.ADVANCE -> context.getString(R.string.debt_statement_action_they_took)
            DebtHistoryEntryKind.PAYMENT -> context.getString(R.string.debt_statement_action_they_returned)
        }
        DebtType.DEBTOR -> when (kind) {
            DebtHistoryEntryKind.ADVANCE -> context.getString(R.string.debt_statement_action_i_took)
            DebtHistoryEntryKind.PAYMENT -> context.getString(R.string.debt_statement_action_i_returned)
        }
    }

    private fun signedAmount(kind: DebtHistoryEntryKind, formatted: String): String =
        when (kind) {
            DebtHistoryEntryKind.ADVANCE -> "− $formatted"
            DebtHistoryEntryKind.PAYMENT -> "+ $formatted"
        }

    private fun remainingLabel(
        context: Context,
        theyOweMe: Long,
        iOweThem: Long,
        currency: String,
    ): String = when {
        theyOweMe > 0L && iOweThem > 0L -> context.getString(
            R.string.debt_statement_remaining_mixed,
            money(theyOweMe, currency),
            money(iOweThem, currency),
        )
        theyOweMe > 0L -> context.getString(
            R.string.debt_statement_remaining_they_owe,
            money(theyOweMe, currency),
        )
        iOweThem > 0L -> context.getString(
            R.string.debt_statement_remaining_i_owe,
            money(iOweThem, currency),
        )
        else -> context.getString(R.string.debt_statement_remaining_settled)
    }

    private fun money(cents: Long, currency: String): String =
        Formatters.currencyFromCents(cents, currency, hide = false)
}
