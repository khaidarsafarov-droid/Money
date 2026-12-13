package com.example.money.domain.model

enum class DebtStatus {
    ACTIVE,
    PARTIAL,
    COMPLETED,
    SETTLED,
    ARCHIVED,
}

fun DebtStatus.isSettled(): Boolean = this == DebtStatus.COMPLETED || this == DebtStatus.SETTLED

/** New writes use ACTIVE until the balance is gone, then SETTLED. */
fun storedDebtStatus(targetCents: Long, currentCents: Long): DebtStatus =
    when (com.example.money.domain.util.MoneyMath.resolveDebtStatus(targetCents, currentCents)) {
        DebtStatus.COMPLETED -> DebtStatus.SETTLED
        else -> DebtStatus.ACTIVE
    }
