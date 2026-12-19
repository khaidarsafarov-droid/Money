package com.example.money.domain.model

enum class DebtHistoryEntryKind {
    ADVANCE,
    PAYMENT,
}

data class DebtHistoryStatementEntry(
    val at: Long,
    val kind: DebtHistoryEntryKind,
    val debtType: DebtType,
    val amountCents: Long,
    val currency: String,
    val note: String,
    val debtId: Long,
    val runningTheyOweMeCents: Long,
    val runningIOweThemCents: Long,
)

data class DebtHistoryCurrencySummary(
    val currency: String,
    val theyBorrowedCents: Long,
    val theyRepaidCents: Long,
    val iBorrowedCents: Long,
    val iRepaidCents: Long,
    val theyOweMeRemainingCents: Long,
    val iOweThemRemainingCents: Long,
) {
    val netTheyOweMeCents: Long
        get() = theyOweMeRemainingCents - iOweThemRemainingCents

    val hasBothDirections: Boolean
        get() = (theyBorrowedCents > 0L || theyOweMeRemainingCents > 0L) &&
            (iBorrowedCents > 0L || iOweThemRemainingCents > 0L)
}

data class DebtHistoryStatement(
    val personName: String,
    val generatedAt: Long,
    val debts: List<Debtor>,
    val entries: List<DebtHistoryStatementEntry>,
    val summaries: List<DebtHistoryCurrencySummary>,
)
