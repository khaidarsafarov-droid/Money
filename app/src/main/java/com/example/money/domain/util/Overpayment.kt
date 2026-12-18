package com.example.money.domain.util

data class Overpayment(
    val remainingMinor: Long,
    val extraMinor: Long,
)

object OverpaymentPlanner {
    fun plan(remainingMinor: Long, enteredMinor: Long): Overpayment? {
        if (enteredMinor <= 0L || remainingMinor <= 0L) return null
        if (enteredMinor <= remainingMinor) return null
        return Overpayment(
            remainingMinor = remainingMinor,
            extraMinor = enteredMinor - remainingMinor,
        )
    }
}
