package com.example.money.ads

enum class AdNetwork {
    ADMOB,
    YANDEX,
}

data class AdNetworkOrder(
    val primary: AdNetwork,
    val fallback: AdNetwork?,
)
