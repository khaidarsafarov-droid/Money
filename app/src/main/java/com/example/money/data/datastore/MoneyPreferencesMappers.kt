package com.example.money.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.longPreferencesKey
import com.example.money.data.locale.AppLanguageStorage
import com.example.money.data.sync.SyncQueueRecorder
import com.example.money.domain.backup.BackupAutopilotPreferences
import com.example.money.domain.backup.BackupCalendarPreferences
import com.example.money.domain.backup.BackupGamificationPreferences
import com.example.money.domain.backup.BackupGoalPsychologyPreferences
import com.example.money.domain.backup.BackupPersonalDebtPreferences
import com.example.money.domain.backup.BackupPreferences
import com.example.money.domain.backup.BackupPrivacyPreferences
import com.example.money.domain.backup.BackupUserPreferences
import com.example.money.domain.backup.BackupVoicePreferences
import com.example.money.domain.backup.BackupWeeklyCheckInPreferences
import com.example.money.domain.sync.SnapshotVoiceSettings
import com.example.money.settings.AppearanceSettings
import com.example.money.settings.AppLanguage
import com.example.money.settings.AppMode
import com.example.money.settings.ThemeMode
import com.example.money.settings.AutopilotSettings
import com.example.money.settings.AutopilotStrategy
import com.example.money.settings.CurrencyRegion
import com.example.money.settings.GamificationState
import com.example.money.settings.FinancialPsychotype
import com.example.money.settings.GoalPsychologyProfile
import com.example.money.settings.PersonalBranchSettings
import com.example.money.settings.PrivacySettings
import com.example.money.settings.CalendarSettings
import com.example.money.settings.UserEmotion
import com.example.money.settings.UserGender
import com.example.money.settings.UserProfile
import com.example.money.settings.WeeklyCheckInSettings
import com.example.money.settings.OnboardingPreferences
import com.example.money.settings.WelcomePreferences
import com.example.money.voice.VoiceGender
import com.example.money.voice.VoiceLanguage
import com.example.money.voice.VoiceReportSettings
import com.example.money.widget.WidgetGoalSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject


internal fun Preferences.toVoiceReportSettings(): VoiceReportSettings =
    VoiceReportSettings(
        enabled = this[MoneyPreferenceKeys.VOICE_REPORTS_ENABLED] ?: false,
        reportHour = this[MoneyPreferenceKeys.VOICE_REPORT_HOUR] ?: VoiceReportSettings.DEFAULT_HOUR,
        reportMinute = this[MoneyPreferenceKeys.VOICE_REPORT_MINUTE] ?: VoiceReportSettings.DEFAULT_MINUTE,
        language = VoiceLanguage.fromStored(this[MoneyPreferenceKeys.VOICE_LANGUAGE]),
        gender = VoiceGender.fromStored(this[MoneyPreferenceKeys.VOICE_GENDER]),
        forceInSilentMode = this[MoneyPreferenceKeys.VOICE_FORCE_SILENT] ?: false,
        lastVoiceReportDate = this[MoneyPreferenceKeys.LAST_VOICE_REPORT_DATE],
        lastAppOpenDate = this[MoneyPreferenceKeys.LAST_APP_OPEN_DATE],
    )

internal fun MutablePreferences.writeVoiceReportSettings(settings: VoiceReportSettings) {
    this[MoneyPreferenceKeys.VOICE_REPORTS_ENABLED] = settings.enabled
    this[MoneyPreferenceKeys.VOICE_REPORT_HOUR] = settings.reportHour
    this[MoneyPreferenceKeys.VOICE_REPORT_MINUTE] = settings.reportMinute
    this[MoneyPreferenceKeys.VOICE_LANGUAGE] = settings.language.name
    this[MoneyPreferenceKeys.VOICE_GENDER] = settings.gender.name
    this[MoneyPreferenceKeys.VOICE_FORCE_SILENT] = settings.forceInSilentMode
    settings.lastVoiceReportDate?.let {
        this[MoneyPreferenceKeys.LAST_VOICE_REPORT_DATE] = it
    } ?: remove(MoneyPreferenceKeys.LAST_VOICE_REPORT_DATE)
    settings.lastAppOpenDate?.let {
        this[MoneyPreferenceKeys.LAST_APP_OPEN_DATE] = it
    } ?: remove(MoneyPreferenceKeys.LAST_APP_OPEN_DATE)
}

internal fun Preferences.toPrivacySettings(): PrivacySettings =
    PrivacySettings(
        hideAmounts = this[MoneyPreferenceKeys.PRIVACY_HIDE_AMOUNTS] ?: false,
        hideOnWidget = this[MoneyPreferenceKeys.PRIVACY_HIDE_ON_WIDGET] ?: false,
    )

internal fun MutablePreferences.writePrivacySettings(settings: PrivacySettings) {
    this[MoneyPreferenceKeys.PRIVACY_HIDE_AMOUNTS] = settings.hideAmounts
    this[MoneyPreferenceKeys.PRIVACY_HIDE_ON_WIDGET] = settings.hideOnWidget
}

internal fun Preferences.toAppearanceSettings(): AppearanceSettings =
    AppearanceSettings(
        themeMode = ThemeMode.fromStored(this[MoneyPreferenceKeys.THEME_MODE]),
        dynamicColor = this[MoneyPreferenceKeys.DYNAMIC_COLOR] ?: false,
    )

internal fun MutablePreferences.writeAppearanceSettings(settings: AppearanceSettings) {
    this[MoneyPreferenceKeys.THEME_MODE] = settings.themeMode.name
    this[MoneyPreferenceKeys.DYNAMIC_COLOR] = settings.dynamicColor
}

internal fun Preferences.toAutopilotSettings(): AutopilotSettings =
    AutopilotSettings(
        enabled = this[MoneyPreferenceKeys.AUTOPILOT_ENABLED] ?: false,
        dailyAmountCents = this[MoneyPreferenceKeys.AUTOPILOT_DAILY_CENTS] ?: 300L,
        strategy = AutopilotStrategy.fromStored(this[MoneyPreferenceKeys.AUTOPILOT_STRATEGY]),
        reminderHour = this[MoneyPreferenceKeys.AUTOPILOT_REMINDER_HOUR] ?: 20,
        reminderMinute = this[MoneyPreferenceKeys.AUTOPILOT_REMINDER_MINUTE] ?: 0,
        roundPaymentsToTen = this[MoneyPreferenceKeys.AUTOPILOT_ROUND_TO_TEN] ?: false,
    )

internal fun MutablePreferences.writeAutopilotSettings(settings: AutopilotSettings) {
    this[MoneyPreferenceKeys.AUTOPILOT_ENABLED] = settings.enabled
    this[MoneyPreferenceKeys.AUTOPILOT_DAILY_CENTS] = settings.dailyAmountCents
    this[MoneyPreferenceKeys.AUTOPILOT_STRATEGY] = settings.strategy.name
    this[MoneyPreferenceKeys.AUTOPILOT_REMINDER_HOUR] = settings.reminderHour
    this[MoneyPreferenceKeys.AUTOPILOT_REMINDER_MINUTE] = settings.reminderMinute
    this[MoneyPreferenceKeys.AUTOPILOT_ROUND_TO_TEN] = settings.roundPaymentsToTen
}

internal fun Preferences.toGamificationState(): GamificationState =
    GamificationState(
        streakCount = this[MoneyPreferenceKeys.GAMIFICATION_STREAK] ?: 0,
        lastPaymentIsoDate = this[MoneyPreferenceKeys.GAMIFICATION_LAST_PAYMENT_ISO],
        unlockedBadges = decodeStringSet(this[MoneyPreferenceKeys.GAMIFICATION_UNLOCKED_BADGES_JSON]),
        lastWinMessage = this[MoneyPreferenceKeys.GAMIFICATION_LAST_WIN],
    )

internal fun MutablePreferences.writeGamificationState(state: GamificationState) {
    this[MoneyPreferenceKeys.GAMIFICATION_STREAK] = state.streakCount
    state.lastPaymentIsoDate?.let {
        this[MoneyPreferenceKeys.GAMIFICATION_LAST_PAYMENT_ISO] = it
    } ?: remove(MoneyPreferenceKeys.GAMIFICATION_LAST_PAYMENT_ISO)
    this[MoneyPreferenceKeys.GAMIFICATION_UNLOCKED_BADGES_JSON] = encodeStringSet(state.unlockedBadges)
    state.lastWinMessage?.let {
        this[MoneyPreferenceKeys.GAMIFICATION_LAST_WIN] = it
    } ?: remove(MoneyPreferenceKeys.GAMIFICATION_LAST_WIN)
}

internal fun encodeStringSet(values: Set<String>): String {
    val array = JSONArray()
    values.forEach { array.put(it) }
    return array.toString()
}

internal fun decodeStringSet(raw: String?): Set<String> {
    if (raw.isNullOrBlank()) return emptySet()
    return try {
        val array = JSONArray(raw)
        buildSet {
            for (index in 0 until array.length()) {
                add(array.getString(index))
            }
        }
    } catch (_: Exception) {
        emptySet()
    }
}

internal fun Preferences.toGoalPsychologyProfile(): GoalPsychologyProfile {
    val psychotypeRaw = this[MoneyPreferenceKeys.GOAL_PSYCHOTYPE]
    return GoalPsychologyProfile(
        psychotype = psychotypeRaw?.let { FinancialPsychotype.fromStored(it) },
        psychotypeAnswersJson = this[MoneyPreferenceKeys.GOAL_PSYCHOTYPE_ANSWERS_JSON] ?: "[]",
        selectedFearIds = decodeStringSet(this[MoneyPreferenceKeys.GOAL_FEARS_JSON]),
        wordPowerEnabled = this[MoneyPreferenceKeys.GOAL_WORD_POWER] ?: true,
        personalMotivation = this[MoneyPreferenceKeys.GOAL_PERSONAL_MOTIVATION] ?: "",
        visionPhotoPath = this[MoneyPreferenceKeys.GOAL_VISION_PHOTO_PATH],
        paydayDayOfMonth = this[MoneyPreferenceKeys.GOAL_PAYDAY_DAY] ?: 25,
        payoffStrategy = this[MoneyPreferenceKeys.GOAL_PAYOFF_STRATEGY] ?: "AVALANCHE",
        weeklyChecklistJson = this[MoneyPreferenceKeys.GOAL_WEEKLY_CHECKLIST_JSON] ?: "{}",
        activeChallengesJson = this[MoneyPreferenceKeys.GOAL_ACTIVE_CHALLENGES_JSON] ?: "[]",
        goalBadges = decodeStringSet(this[MoneyPreferenceKeys.GOAL_BADGES_JSON]),
        psychotypeTestCompleted = this[MoneyPreferenceKeys.GOAL_PSYCHOTYPE_COMPLETED] ?: false,
    )
}

internal fun MutablePreferences.writeGoalPsychologyProfile(profile: GoalPsychologyProfile) {
    profile.psychotype?.let {
        this[MoneyPreferenceKeys.GOAL_PSYCHOTYPE] = it.name
    } ?: remove(MoneyPreferenceKeys.GOAL_PSYCHOTYPE)
    this[MoneyPreferenceKeys.GOAL_PSYCHOTYPE_ANSWERS_JSON] = profile.psychotypeAnswersJson
    this[MoneyPreferenceKeys.GOAL_PSYCHOTYPE_COMPLETED] = profile.psychotypeTestCompleted
    this[MoneyPreferenceKeys.GOAL_FEARS_JSON] = encodeStringSet(profile.selectedFearIds)
    this[MoneyPreferenceKeys.GOAL_WORD_POWER] = profile.wordPowerEnabled
    this[MoneyPreferenceKeys.GOAL_PERSONAL_MOTIVATION] = profile.personalMotivation
    profile.visionPhotoPath?.let {
        this[MoneyPreferenceKeys.GOAL_VISION_PHOTO_PATH] = it
    } ?: remove(MoneyPreferenceKeys.GOAL_VISION_PHOTO_PATH)
    this[MoneyPreferenceKeys.GOAL_PAYDAY_DAY] = profile.paydayDayOfMonth
    this[MoneyPreferenceKeys.GOAL_PAYOFF_STRATEGY] = profile.payoffStrategy
    this[MoneyPreferenceKeys.GOAL_WEEKLY_CHECKLIST_JSON] = profile.weeklyChecklistJson
    this[MoneyPreferenceKeys.GOAL_ACTIVE_CHALLENGES_JSON] = profile.activeChallengesJson
    this[MoneyPreferenceKeys.GOAL_BADGES_JSON] = encodeStringSet(profile.goalBadges)
}

internal fun Preferences.toUserProfile(): UserProfile {
    val ageRaw = this[MoneyPreferenceKeys.USER_AGE]
    return UserProfile(
        displayName = this[MoneyPreferenceKeys.USER_DISPLAY_NAME] ?: "",
        gender = UserGender.fromStored(this[MoneyPreferenceKeys.USER_GENDER]),
        age = ageRaw?.takeIf { it > 0 },
        customFear = this[MoneyPreferenceKeys.USER_CUSTOM_FEAR] ?: "",
        goalText = this[MoneyPreferenceKeys.USER_GOAL_TEXT] ?: "",
        emotion = UserEmotion.fromStored(this[MoneyPreferenceKeys.USER_EMOTION]),
        priority = this[MoneyPreferenceKeys.USER_PRIORITY] ?: "",
        onboardingCompleted = this[MoneyPreferenceKeys.ONBOARDING_COMPLETED] ?: false,
    )
}

internal fun MutablePreferences.writeUserProfile(profile: UserProfile) {
    this[MoneyPreferenceKeys.USER_DISPLAY_NAME] = profile.displayName
    this[MoneyPreferenceKeys.USER_GENDER] = profile.gender.name
    profile.age?.let { this[MoneyPreferenceKeys.USER_AGE] = it } ?: remove(MoneyPreferenceKeys.USER_AGE)
    this[MoneyPreferenceKeys.USER_CUSTOM_FEAR] = profile.customFear
    this[MoneyPreferenceKeys.USER_GOAL_TEXT] = profile.goalText
    profile.emotion?.let { this[MoneyPreferenceKeys.USER_EMOTION] = it.name }
        ?: remove(MoneyPreferenceKeys.USER_EMOTION)
    this[MoneyPreferenceKeys.USER_PRIORITY] = profile.priority
    this[MoneyPreferenceKeys.ONBOARDING_COMPLETED] = profile.onboardingCompleted
}

internal fun Preferences.toCalendarSettings(): CalendarSettings =
    CalendarSettings(
        autoSyncEnabled = this[MoneyPreferenceKeys.CALENDAR_AUTO_SYNC] ?: true,
        remindOneDayBefore = this[MoneyPreferenceKeys.CALENDAR_REMIND_1D] ?: true,
        remindThreeDaysBefore = this[MoneyPreferenceKeys.CALENDAR_REMIND_3D] ?: false,
        remindOnDueDay = this[MoneyPreferenceKeys.CALENDAR_REMIND_DUE] ?: true,
        useDebtsCalendar = this[MoneyPreferenceKeys.CALENDAR_USE_DEBTS_CAL] ?: true,
        debtsCalendarId = this[MoneyPreferenceKeys.CALENDAR_DEBTS_CAL_ID],
        permissionRequested = this[MoneyPreferenceKeys.CALENDAR_PERMISSION_REQUESTED] ?: false,
    )

internal fun MutablePreferences.writeCalendarSettings(settings: CalendarSettings) {
    this[MoneyPreferenceKeys.CALENDAR_AUTO_SYNC] = settings.autoSyncEnabled
    this[MoneyPreferenceKeys.CALENDAR_REMIND_1D] = settings.remindOneDayBefore
    this[MoneyPreferenceKeys.CALENDAR_REMIND_3D] = settings.remindThreeDaysBefore
    this[MoneyPreferenceKeys.CALENDAR_REMIND_DUE] = settings.remindOnDueDay
    this[MoneyPreferenceKeys.CALENDAR_USE_DEBTS_CAL] = settings.useDebtsCalendar
    settings.debtsCalendarId?.let {
        this[MoneyPreferenceKeys.CALENDAR_DEBTS_CAL_ID] = it
    } ?: remove(MoneyPreferenceKeys.CALENDAR_DEBTS_CAL_ID)
    this[MoneyPreferenceKeys.CALENDAR_PERMISSION_REQUESTED] = settings.permissionRequested
}

internal fun Preferences.toPersonalBranchSettings(): PersonalBranchSettings =
    PersonalBranchSettings(
        debtNotificationsEnabled = this[MoneyPreferenceKeys.PERSONAL_DEBT_NOTIFICATIONS_ENABLED] ?: true,
        clientNotificationsEnabled = this[MoneyPreferenceKeys.CLIENT_DEBT_NOTIFICATIONS_ENABLED] ?: true,
        debtAdvanceRemind1Day = this[MoneyPreferenceKeys.PERSONAL_DEBT_ADVANCE_1D] ?: true,
        debtAdvanceRemind3Days = this[MoneyPreferenceKeys.PERSONAL_DEBT_ADVANCE_3D] ?: true,
        debtAutoMessageEnabled = this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_MESSAGE_ENABLED] ?: false,
        debtAutoMessageSms = this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_SMS] ?: true,
        debtAutoMessageWhatsapp = this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_WHATSAPP] ?: true,
        debtAutoMessageTelegram = this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_TELEGRAM] ?: false,
        debtAutoMessageEmail = this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_EMAIL] ?: true,
        debtDirectSmsEnabled = this[MoneyPreferenceKeys.PERSONAL_DEBT_DIRECT_SMS] ?: false,
        reminderHour = (this[MoneyPreferenceKeys.PERSONAL_DEBT_REMINDER_HOUR] ?: 9).coerceIn(0, 23),
        reminderMinute = (this[MoneyPreferenceKeys.PERSONAL_DEBT_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
    )

internal fun MutablePreferences.writePersonalBranchSettings(settings: PersonalBranchSettings) {
    this[MoneyPreferenceKeys.PERSONAL_DEBT_NOTIFICATIONS_ENABLED] = settings.debtNotificationsEnabled
    this[MoneyPreferenceKeys.CLIENT_DEBT_NOTIFICATIONS_ENABLED] = settings.clientNotificationsEnabled
    this[MoneyPreferenceKeys.PERSONAL_DEBT_ADVANCE_1D] = settings.debtAdvanceRemind1Day
    this[MoneyPreferenceKeys.PERSONAL_DEBT_ADVANCE_3D] = settings.debtAdvanceRemind3Days
    this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_MESSAGE_ENABLED] = settings.debtAutoMessageEnabled
    this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_SMS] = settings.debtAutoMessageSms
    this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_WHATSAPP] = settings.debtAutoMessageWhatsapp
    this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_TELEGRAM] = settings.debtAutoMessageTelegram
    this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_EMAIL] = settings.debtAutoMessageEmail
    this[MoneyPreferenceKeys.PERSONAL_DEBT_DIRECT_SMS] = settings.debtDirectSmsEnabled
    this[MoneyPreferenceKeys.PERSONAL_DEBT_REMINDER_HOUR] = settings.reminderHour.coerceIn(0, 23)
    this[MoneyPreferenceKeys.PERSONAL_DEBT_REMINDER_MINUTE] = settings.reminderMinute.coerceIn(0, 59)
}

internal fun Preferences.toPersonalDebtAutoMessageDedupMap(): Map<String, Long> = runCatching {
    val json = this[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_MSG_DEDUP_JSON] ?: return emptyMap()
    val objectJson = JSONObject(json)
    buildMap {
        objectJson.keys().forEach { key ->
            put(key, objectJson.getLong(key))
        }
    }
}.getOrDefault(emptyMap())

internal fun encodeLongMap(map: Map<String, Long>): String {
    val objectJson = JSONObject()
    map.forEach { (key, value) -> objectJson.put(key, value) }
    return objectJson.toString()
}
