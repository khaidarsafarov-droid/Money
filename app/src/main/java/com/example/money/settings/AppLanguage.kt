package com.example.money.settings

import java.util.Locale

enum class AppLanguage {
    SYSTEM,
    RU,
    EN,
    TG,
    ;

    fun toLocale(): Locale? = when (this) {
        SYSTEM -> null
        RU -> Locale.forLanguageTag("ru-RU")
        EN -> Locale.US
        TG -> Locale.forLanguageTag("tg-TJ")
    }

    companion object {
        fun fromStored(value: String?): AppLanguage = when (value?.uppercase()) {
            "RU" -> RU
            "EN" -> EN
            "TG" -> TG
            else -> SYSTEM
        }
    }
}
