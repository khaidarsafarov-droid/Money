package com.example.money.domain.util

object PaymentQuickAmounts {

    fun percentOfRemaining(remainingCents: Long, percent: Int): Long {
        if (remainingCents <= 0L || percent <= 0) return 0L
        if (percent >= 100) return remainingCents
        val raw = (remainingCents * percent) / 100L
        return raw.coerceAtLeast(1L).coerceAtMost(remainingCents)
    }
}
