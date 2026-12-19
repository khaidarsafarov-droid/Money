package com.example.money.domain.util

import com.example.money.domain.model.DebtAdvance
import com.example.money.domain.model.DebtHistoryCurrencySummary
import com.example.money.domain.model.DebtHistoryEntryKind
import com.example.money.domain.model.DebtHistoryStatement
import com.example.money.domain.model.DebtHistoryStatementEntry
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor

object DebtHistoryStatementEngine {

    fun debtsForPerson(allDebts: List<Debtor>, selected: Debtor): List<Debtor> {
        val lookupKey = selected.contactLookupKey?.takeIf { it.isNotBlank() }
        return allDebts.filter { debt ->
            debt.id == selected.id || belongsToSamePerson(selected, debt, lookupKey)
        }.distinctBy { it.id }
            .ifEmpty { listOf(selected) }
    }

    fun debtsForContact(allDebts: List<Debtor>, lookupKey: String): List<Debtor> =
        allDebts.filter { it.contactLookupKey == lookupKey }

    fun build(
        personName: String,
        debts: List<Debtor>,
        generatedAt: Long,
    ): DebtHistoryStatement {
        val orderedDebts = debts.sortedWith(compareBy<Debtor> { it.dateGiven }.thenBy { it.id })
        val rawEntries = orderedDebts.flatMap { debt -> entriesFor(debt) }
            .sortedWith(
                compareBy<RawEntry> { it.at }
                    .thenBy { it.debtId }
                    .thenBy { if (it.kind == DebtHistoryEntryKind.ADVANCE) 0 else 1 },
            )

        val theyOwe = mutableMapOf<String, Long>()
        val iOwe = mutableMapOf<String, Long>()
        val entries = rawEntries.map { raw ->
            when (raw.debtType) {
                DebtType.CREDITOR -> {
                    val current = theyOwe[raw.currency] ?: 0L
                    theyOwe[raw.currency] = when (raw.kind) {
                        DebtHistoryEntryKind.ADVANCE -> current + raw.amountCents
                        DebtHistoryEntryKind.PAYMENT -> (current - raw.amountCents).coerceAtLeast(0L)
                    }
                }
                DebtType.DEBTOR -> {
                    val current = iOwe[raw.currency] ?: 0L
                    iOwe[raw.currency] = when (raw.kind) {
                        DebtHistoryEntryKind.ADVANCE -> current + raw.amountCents
                        DebtHistoryEntryKind.PAYMENT -> (current - raw.amountCents).coerceAtLeast(0L)
                    }
                }
            }
            DebtHistoryStatementEntry(
                at = raw.at,
                kind = raw.kind,
                debtType = raw.debtType,
                amountCents = raw.amountCents,
                currency = raw.currency,
                note = raw.note,
                debtId = raw.debtId,
                runningTheyOweMeCents = theyOwe[raw.currency] ?: 0L,
                runningIOweThemCents = iOwe[raw.currency] ?: 0L,
            )
        }

        val currencies = (
            orderedDebts.map { it.currency.ifBlank { "USD" } } +
                entries.map { it.currency }
            ).distinct()

        val summaries = currencies.map { currency ->
            val ofCurrency = orderedDebts.filter { it.currency.ifBlank { "USD" } == currency }
            val creditor = ofCurrency.filter { it.debtType == DebtType.CREDITOR }
            val debtor = ofCurrency.filter { it.debtType == DebtType.DEBTOR }
            DebtHistoryCurrencySummary(
                currency = currency,
                theyBorrowedCents = creditor.sumOf { borrowedCents(it) },
                theyRepaidCents = creditor.sumOf { repaidCents(it) },
                iBorrowedCents = debtor.sumOf { borrowedCents(it) },
                iRepaidCents = debtor.sumOf { repaidCents(it) },
                theyOweMeRemainingCents = creditor.filter { !it.isPaid }.sumOf { it.remainingAmountCents },
                iOweThemRemainingCents = debtor.filter { !it.isPaid }.sumOf { it.remainingAmountCents },
            )
        }

        return DebtHistoryStatement(
            personName = personName,
            generatedAt = generatedAt,
            debts = orderedDebts,
            entries = entries,
            summaries = summaries,
        )
    }

    private fun belongsToSamePerson(
        selected: Debtor,
        other: Debtor,
        lookupKey: String?,
    ): Boolean {
        if (lookupKey != null) {
            return other.contactLookupKey == lookupKey
        }
        return ClientIdentity.sameParty(selected.name, selected.phone, other.name, other.phone)
    }

    private fun entriesFor(debt: Debtor): List<RawEntry> {
        val currency = debt.currency.ifBlank { "USD" }
        val advances = debt.advances.ifEmpty {
            listOf(
                DebtAdvance(
                    debtorId = debt.id,
                    amountCents = debt.targetAmountCents,
                    currency = currency,
                    givenAt = debt.dateGiven,
                    note = debt.note,
                    mode = debt.mode,
                ),
            ).filter { it.amountCents > 0L }
        }
        val advanceRows = advances.map { advance ->
            RawEntry(
                at = advance.givenAt,
                kind = DebtHistoryEntryKind.ADVANCE,
                debtType = debt.debtType,
                amountCents = advance.amountCents,
                currency = advance.currency.ifBlank { currency },
                note = advance.note.ifBlank { debt.note },
                debtId = debt.id,
            )
        }
        val paymentRows = debt.paymentHistory.map { payment ->
            RawEntry(
                at = payment.paidAt,
                kind = DebtHistoryEntryKind.PAYMENT,
                debtType = debt.debtType,
                amountCents = payment.amountCents,
                currency = payment.currency.ifBlank { currency },
                note = "",
                debtId = debt.id,
            )
        }
        return advanceRows + paymentRows
    }

    private fun borrowedCents(debt: Debtor): Long {
        val advancesTotal = debt.advances.sumOf { it.amountCents }
        return if (advancesTotal > 0L) advancesTotal else debt.targetAmountCents
    }

    private fun repaidCents(debt: Debtor): Long {
        val paymentsTotal = debt.paymentHistory.sumOf { it.amountCents }
        return if (paymentsTotal > 0L) paymentsTotal else debt.currentAmountCents
    }

    private data class RawEntry(
        val at: Long,
        val kind: DebtHistoryEntryKind,
        val debtType: DebtType,
        val amountCents: Long,
        val currency: String,
        val note: String,
        val debtId: Long,
    )
}
