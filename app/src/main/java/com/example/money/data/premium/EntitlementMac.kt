package com.example.money.data.premium

interface EntitlementMac {
    fun sign(payload: ByteArray): ByteArray
    fun verify(payload: ByteArray, mac: ByteArray): Boolean
}
