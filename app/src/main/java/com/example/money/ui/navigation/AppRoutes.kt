package com.example.money.ui.navigation

/** Typed routes for Navigation Compose — replaces boolean screen flags. */
object AppRoutes {
    const val HOME = "home"
    const val APP_LANGUAGE = "app_language"
    const val APPEARANCE_SETTINGS = "appearance_settings"
    const val PRIVACY_SETTINGS = "privacy_settings"
    const val CALENDAR_SETTINGS = "calendar_settings"
    const val DEBT_NOTIFICATION_SETTINGS = "debt_notification_settings"
    const val REMINDERS_SETTINGS = "reminders_settings"
    const val BACKUP_SETTINGS = "backup_settings"
    const val TRASH = "trash"
    const val GOAL_DETAIL = "goals/{goalId}"
    const val PREMIUM_SETTINGS = "premium_settings"
    const val PAYWALL = "paywall/{source}"

    fun goalDetail(id: Long): String = "goals/$id"

    fun paywall(source: String): String = "paywall/$source"
}
