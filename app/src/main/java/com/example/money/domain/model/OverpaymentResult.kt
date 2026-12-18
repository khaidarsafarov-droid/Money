package com.example.money.domain.model

sealed class OverpaymentResult {
    data object Settled : OverpaymentResult()
    data class CounterOpened(val debtId: Long) : OverpaymentResult()
    data object Rejected : OverpaymentResult()
}
