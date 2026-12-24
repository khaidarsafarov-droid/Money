package com.example.money.data.premium

object AppLockPinPolicy {
    const val MIN_PIN_LENGTH = 4

    fun canEnableLock(pinDraft: String, pinAlreadySet: Boolean): Boolean =
        pinAlreadySet || pinDraft.length >= MIN_PIN_LENGTH
}
