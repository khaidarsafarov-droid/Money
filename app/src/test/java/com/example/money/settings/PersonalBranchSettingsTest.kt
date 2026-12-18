package com.example.money.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalBranchSettingsTest {

    @Test
    fun autoChannels_areOffWhenTheMasterToggleIsOff() {
        val settings = PersonalBranchSettings(
            debtAutoMessageEnabled = false,
            debtAutoMessageSms = true,
            debtAutoMessageWhatsapp = true,
        )
        assertTrue(settings.enabledAutoChannels().isEmpty())
    }

    @Test
    fun autoChannels_followTheChildTogglesWhenTheMasterIsOn() {
        val settings = PersonalBranchSettings(
            debtAutoMessageEnabled = true,
            debtAutoMessageSms = true,
            debtAutoMessageWhatsapp = false,
            debtAutoMessageTelegram = true,
            debtAutoMessageEmail = false,
        )
        assertEquals(listOf("SMS", "TELEGRAM"), settings.enabledAutoChannels().map { it.name })
    }
}
