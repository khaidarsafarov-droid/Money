package com.example.money.data.premium

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPinPolicyTest {

    @Test
    fun lockRequiresSavedOrDraftPinOfFourDigits() {
        assertFalse(AppLockPinPolicy.canEnableLock(pinDraft = "", pinAlreadySet = false))
        assertFalse(AppLockPinPolicy.canEnableLock(pinDraft = "123", pinAlreadySet = false))
        assertTrue(AppLockPinPolicy.canEnableLock(pinDraft = "1234", pinAlreadySet = false))
        assertTrue(AppLockPinPolicy.canEnableLock(pinDraft = "", pinAlreadySet = true))
    }
}
