package com.example.money.domain.premium

enum class ReminderTone {
    SOFT,
    SHOP,
    BUSINESS,
}

enum class ReminderLanguage {
    RUSSIAN,
    TAJIK,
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
            "Ҳурматли {name}, мувофиқи ҳисоб бақия {balance}. Муҳлати пардохт: {due}."
    }
}
