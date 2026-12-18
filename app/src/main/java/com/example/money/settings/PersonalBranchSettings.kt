package com.example.money.settings

import com.example.money.messaging.MessagingChannel

data class PersonalBranchSettings(
    val debtNotificationsEnabled: Boolean = true,
    val debtAdvanceRemind1Day: Boolean = true,
    val debtAdvanceRemind3Days: Boolean = true,
    val debtAutoMessageEnabled: Boolean = false,
    val debtAutoMessageSms: Boolean = true,
    val debtAutoMessageWhatsapp: Boolean = true,
    val debtAutoMessageTelegram: Boolean = false,
    val debtAutoMessageEmail: Boolean = true,
    val debtDirectSmsEnabled: Boolean = false,
    val clientNotificationsEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
) {
    fun notificationsEnabledFor(mode: AppMode): Boolean = when (mode) {
        AppMode.PERSONAL -> debtNotificationsEnabled
        AppMode.PROFESSIONAL -> clientNotificationsEnabled
    }

    fun enabledAutoChannels(): List<MessagingChannel> = buildList {
        if (!debtAutoMessageEnabled) return emptyList()
        if (debtAutoMessageSms) add(MessagingChannel.SMS)
        if (debtAutoMessageWhatsapp) add(MessagingChannel.WHATSAPP)
        if (debtAutoMessageTelegram) add(MessagingChannel.TELEGRAM)
        if (debtAutoMessageEmail) add(MessagingChannel.EMAIL)
    }
}
