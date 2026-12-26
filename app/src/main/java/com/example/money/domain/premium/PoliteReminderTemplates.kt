package com.example.money.domain.premium

import java.util.Locale

enum class ReminderTone {
    SOFT,
    SHOP,
    BUSINESS,
}

enum class ReminderLanguage {
    RUSSIAN,
    TAJIK,
    ENGLISH,
    ;

    companion object {
        fun forLocale(locale: Locale = Locale.getDefault()): ReminderLanguage = when {
            locale.language.startsWith("tg", ignoreCase = true) -> TAJIK
            locale.language.startsWith("en", ignoreCase = true) -> ENGLISH
            else -> RUSSIAN
        }
    }
}

object PoliteReminderTemplates {
    fun render(
        tone: ReminderTone,
        language: ReminderLanguage,
        name: String,
        balance: String,
        dueDate: String,
    ): String {
        val template = when (language) {
            ReminderLanguage.RUSSIAN -> russian(tone)
            ReminderLanguage.TAJIK -> tajik(tone)
            ReminderLanguage.ENGLISH -> english(tone)
        }
        return template
            .replace("{name}", name)
            .replace("{balance}", balance)
            .replace("{due}", dueDate)
    }

    private fun russian(tone: ReminderTone): String = when (tone) {
        ReminderTone.SOFT ->
            "Здравствуйте, {name}! Напоминаю по-дружески: остаток {balance}. Если удобно, можно закрыть до {due}."
        ReminderTone.SHOP ->
            "{name}, добрый день! По вашей покупке осталось {balance}. Будем благодарны за оплату до {due}."
        ReminderTone.BUSINESS ->
            "Уважаемый(ая) {name}, по учёту остаток {balance}. Срок оплаты: {due}."
    }

    private fun tajik(tone: ReminderTone): String = when (tone) {
        ReminderTone.SOFT ->
            "Салом, {name}! Бо эҳтиром ёдовар мешавам: бақия {balance}. Агар қулай бошад, то {due} пӯшондан мумкин аст."
        ReminderTone.SHOP ->
            "{name}, рӯз ба хайр! Аз хариди шумо {balance} боқӣ мондааст. Миннатдор мешавем, агар то {due} пардохт кунед."
        ReminderTone.BUSINESS ->
            "Муҳтарам {name}, мувофиқи ҳисоб бақия {balance}. Муҳлати пардохт: {due}."
    }

    private fun english(tone: ReminderTone): String = when (tone) {
        ReminderTone.SOFT ->
            "Hi {name}, just a friendly reminder: the remaining balance is {balance}. If convenient, please settle it by {due}."
        ReminderTone.SHOP ->
            "Hello {name}! The remaining balance for your purchase is {balance}. We would appreciate payment by {due}."
        ReminderTone.BUSINESS ->
            "Dear {name}, according to our records the remaining balance is {balance}. Payment due date: {due}."
    }
}
