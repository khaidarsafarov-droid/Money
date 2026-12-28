package com.example.money.data.backup

import com.example.money.domain.backup.BackupAutopilotPreferences
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupClient
import com.example.money.domain.backup.BackupCalendarPreferences
import com.example.money.domain.backup.BackupDebtPayment
import com.example.money.domain.backup.BackupDebtor
import com.example.money.domain.backup.BackupException
import com.example.money.domain.backup.BackupExpense
import com.example.money.domain.backup.BackupFormatException
import com.example.money.domain.backup.BackupGamificationPreferences
import com.example.money.domain.backup.BackupGoal
import com.example.money.domain.backup.BackupGoalAction
import com.example.money.domain.backup.BackupGoalPsychologyPreferences
import com.example.money.domain.backup.BackupNote
import com.example.money.domain.backup.BackupNoteLine
import com.example.money.domain.backup.BackupIntegrityException
import com.example.money.domain.backup.BackupLuckDiaryEntry
import com.example.money.domain.backup.BackupManifest
import com.example.money.domain.backup.BackupPersonalDebtPreferences
import com.example.money.domain.backup.BackupPreferences
import com.example.money.domain.backup.BackupPreview
import com.example.money.domain.backup.BackupPrivacyPreferences
import com.example.money.domain.backup.BackupRecordCounts
import com.example.money.domain.backup.BackupTransfer
import com.example.money.domain.backup.BackupUserPreferences
import com.example.money.domain.backup.BackupValidationException
import com.example.money.domain.backup.BackupVisionImage
import com.example.money.domain.backup.BackupVoicePreferences
import com.example.money.domain.backup.BackupWeeklyCheckInPreferences
import com.example.money.domain.backup.UnsupportedBackupVersionException
import kotlin.io.encoding.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.security.MessageDigest


internal fun decodeCounts(json: JSONObject): BackupRecordCounts {
    val counts = BackupRecordCounts(
        goals = json.getInt(BackupBundleKeys.KEY_GOALS),
        debtors = json.getInt(BackupBundleKeys.KEY_DEBTORS),
        debtPayments = json.getInt(BackupBundleKeys.KEY_DEBT_PAYMENTS),
        transfers = json.getInt(BackupBundleKeys.KEY_TRANSFERS),
        expenses = json.getInt(BackupBundleKeys.KEY_EXPENSES),
        luckDiaryEntries = json.getInt(BackupBundleKeys.KEY_LUCK_DIARY_ENTRIES),
        goalActions = json.optInt(BackupBundleKeys.KEY_GOAL_ACTIONS, 0),
        notes = json.optInt(BackupBundleKeys.KEY_NOTES, 0),
        noteLines = json.optInt(BackupBundleKeys.KEY_NOTE_LINES, 0),
        clients = json.optInt(BackupBundleKeys.KEY_CLIENTS, 0),
        debtAdvances = json.optInt(BackupBundleKeys.KEY_DEBT_ADVANCES, 0),
    )
    if (json.getInt(BackupBundleKeys.KEY_TOTAL) != counts.total) {
        throw BackupIntegrityException("Backup manifest total record count is invalid")
    }
    return counts
}

internal fun decodeGoal(json: JSONObject): BackupGoal =
    BackupGoal(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        name = json.getString(BackupBundleKeys.KEY_NAME),
        targetAmountCents = json.getLong(BackupBundleKeys.KEY_TARGET_AMOUNT_CENTS),
        currentAmountCents = json.getLong(BackupBundleKeys.KEY_CURRENT_AMOUNT_CENTS),
        currency = json.getString(BackupBundleKeys.KEY_CURRENCY),
        updatedAtEpochMillis = json.getLong(BackupBundleKeys.KEY_UPDATED_AT),
        deadlineEpochMillis = json.optionalLong(BackupBundleKeys.KEY_DEADLINE),
        kind = json.optionalString(BackupBundleKeys.KEY_KIND) ?: BackupBundleKeys.DEFAULT_GOAL_KIND,
        mode = json.optMode(),
        logicalClock = json.optLong(BackupBundleKeys.KEY_LOGICAL_CLOCK, 0L),
        originDeviceId = json.optString(BackupBundleKeys.KEY_ORIGIN_DEVICE_ID, ""),
    )

internal fun decodeGoalAction(json: JSONObject): BackupGoalAction =
    BackupGoalAction(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        goalSyncId = json.getString(BackupBundleKeys.KEY_GOAL_SYNC_ID),
        title = json.getString(BackupBundleKeys.KEY_TITLE),
        completed = json.getBoolean(BackupBundleKeys.KEY_COMPLETED),
        sortOrder = json.getInt(BackupBundleKeys.KEY_SORT_ORDER),
        occurredAtEpochMillis = json.optionalLong(BackupBundleKeys.KEY_OCCURRED_AT) ?: json.getLong(BackupBundleKeys.KEY_UPDATED_AT),
        updatedAtEpochMillis = json.getLong(BackupBundleKeys.KEY_UPDATED_AT),
    )

internal fun decodeNote(json: JSONObject): BackupNote =
    BackupNote(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        title = json.getString(BackupBundleKeys.KEY_TITLE),
        kind = json.getString(BackupBundleKeys.KEY_KIND),
        body = json.optString(BackupBundleKeys.KEY_BODY, ""),
        mark = json.optString(BackupBundleKeys.KEY_MARK, "NONE"),
        closed = json.optBoolean(BackupBundleKeys.KEY_CLOSED, false),
        createdAtEpochMillis = json.getLong(BackupBundleKeys.KEY_CREATED_AT),
        updatedAtEpochMillis = json.getLong(BackupBundleKeys.KEY_UPDATED_AT),
        mode = json.optMode(),
        pinned = json.optBoolean(BackupBundleKeys.KEY_PINNED, false),
    )

internal fun decodeNoteLine(json: JSONObject): BackupNoteLine =
    BackupNoteLine(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        noteSyncId = json.getString(BackupBundleKeys.KEY_NOTE_SYNC_ID),
        label = json.getString(BackupBundleKeys.KEY_LABEL),
        amountCents = json.getLong(BackupBundleKeys.KEY_AMOUNT_CENTS),
        sortOrder = json.getInt(BackupBundleKeys.KEY_SORT_ORDER),
        occurredAtEpochMillis = json.optionalLong(BackupBundleKeys.KEY_OCCURRED_AT) ?: json.getLong(BackupBundleKeys.KEY_UPDATED_AT),
        updatedAtEpochMillis = json.getLong(BackupBundleKeys.KEY_UPDATED_AT),
    )

internal fun decodeDebtor(json: JSONObject): BackupDebtor =
    BackupDebtor(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        name = json.getString(BackupBundleKeys.KEY_NAME),
        targetAmountCents = json.getLong(BackupBundleKeys.KEY_TARGET_AMOUNT_CENTS),
        currentAmountCents = json.getLong(BackupBundleKeys.KEY_CURRENT_AMOUNT_CENTS),
        currency = json.getString(BackupBundleKeys.KEY_CURRENCY),
        status = json.getString(BackupBundleKeys.KEY_STATUS),
        debtType = json.getString(BackupBundleKeys.KEY_DEBT_TYPE),
        affectsBalance = json.getBoolean(BackupBundleKeys.KEY_AFFECTS_BALANCE),
        note = json.getString(BackupBundleKeys.KEY_NOTE),
        dateGivenEpochMillis = json.getLong(BackupBundleKeys.KEY_DATE_GIVEN),
        dateDueEpochMillis = json.getLong(BackupBundleKeys.KEY_DATE_DUE),
        loanCategory = json.getString(BackupBundleKeys.KEY_LOAN_CATEGORY),
        interestRateBps = json.getInt(BackupBundleKeys.KEY_INTEREST_RATE_BPS),
        phone = json.getString(BackupBundleKeys.KEY_PHONE),
        email = json.getString(BackupBundleKeys.KEY_EMAIL),
        mode = json.optMode(),
        clientSyncId = json.optionalString(BackupBundleKeys.KEY_CLIENT_SYNC_ID),
        logicalClock = json.optLong(BackupBundleKeys.KEY_LOGICAL_CLOCK, 0L),
        originDeviceId = json.optString(BackupBundleKeys.KEY_ORIGIN_DEVICE_ID, ""),
    )

internal fun decodeDebtAdvance(json: JSONObject): com.example.money.domain.backup.BackupDebtAdvance =
    com.example.money.domain.backup.BackupDebtAdvance(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        debtorSyncId = json.getString(BackupBundleKeys.KEY_DEBTOR_SYNC_ID),
        amountCents = json.getLong(BackupBundleKeys.KEY_AMOUNT_CENTS),
        currency = json.getString(BackupBundleKeys.KEY_CURRENCY),
        givenAtEpochMillis = json.getLong(BackupBundleKeys.KEY_GIVEN_AT),
        note = json.optString(BackupBundleKeys.KEY_NOTE, ""),
        updatedAtEpochMillis = json.getLong(BackupBundleKeys.KEY_UPDATED_AT),
        mode = json.optMode(),
    )

internal fun decodeDebtPayment(json: JSONObject): BackupDebtPayment =
    BackupDebtPayment(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        debtorSyncId = json.getString(BackupBundleKeys.KEY_DEBTOR_SYNC_ID),
        amountCents = json.getLong(BackupBundleKeys.KEY_AMOUNT_CENTS),
        currency = json.getString(BackupBundleKeys.KEY_CURRENCY),
        paidAtEpochMillis = json.getLong(BackupBundleKeys.KEY_PAID_AT),
        affectsBalance = json.getBoolean(BackupBundleKeys.KEY_AFFECTS_BALANCE),
        mode = json.optMode(),
    )

internal fun decodeTransfer(json: JSONObject): BackupTransfer =
    BackupTransfer(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        amount = json.getDouble(BackupBundleKeys.KEY_AMOUNT),
        dateEpochMillis = json.getLong(BackupBundleKeys.KEY_DATE),
        isConfirmed = json.getBoolean(BackupBundleKeys.KEY_IS_CONFIRMED),
        goalSyncId = json.optionalString(BackupBundleKeys.KEY_GOAL_SYNC_ID),
        debtorSyncId = json.optionalString(BackupBundleKeys.KEY_DEBTOR_SYNC_ID),
        debtPaymentSyncId = json.optionalString(BackupBundleKeys.KEY_DEBT_PAYMENT_SYNC_ID),
        note = json.getString(BackupBundleKeys.KEY_NOTE),
        mode = json.optMode(),
    )

internal fun decodeExpense(json: JSONObject): BackupExpense =
    BackupExpense(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        amount = json.getDouble(BackupBundleKeys.KEY_AMOUNT),
        category = json.getString(BackupBundleKeys.KEY_CATEGORY),
        dateEpochMillis = json.getLong(BackupBundleKeys.KEY_DATE),
        note = json.getString(BackupBundleKeys.KEY_NOTE),
        isConfirmed = json.getBoolean(BackupBundleKeys.KEY_IS_CONFIRMED),
        debtorSyncId = json.optionalString(BackupBundleKeys.KEY_DEBTOR_SYNC_ID),
        debtPaymentSyncId = json.optionalString(BackupBundleKeys.KEY_DEBT_PAYMENT_SYNC_ID),
        goalSyncId = json.optionalString(BackupBundleKeys.KEY_GOAL_SYNC_ID),
        mode = json.optMode(),
    )

internal fun decodeLuckDiaryEntry(json: JSONObject): BackupLuckDiaryEntry =
    BackupLuckDiaryEntry(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        entryDateEpochMillis = json.getLong(BackupBundleKeys.KEY_ENTRY_DATE),
        note = json.getString(BackupBundleKeys.KEY_NOTE),
        amountCents = json.optionalLong(BackupBundleKeys.KEY_AMOUNT_CENTS),
        category = json.getString(BackupBundleKeys.KEY_CATEGORY),
        createdAtEpochMillis = json.getLong(BackupBundleKeys.KEY_CREATED_AT),
    )

internal fun decodePreferences(json: JSONObject): BackupPreferences =
    BackupPreferences(
        appLanguage = json.getString(BackupBundleKeys.KEY_APP_LANGUAGE),
        currencyRegion = json.getString(BackupBundleKeys.KEY_CURRENCY_REGION),
        welcomeSeen = json.getBoolean(BackupBundleKeys.KEY_WELCOME_SEEN),
        voice = decodeVoicePreferences(json.requiredObject(BackupBundleKeys.KEY_VOICE)),
        privacy = decodePrivacyPreferences(json.requiredObject(BackupBundleKeys.KEY_PRIVACY)),
        gamification = decodeGamificationPreferences(json.requiredObject(BackupBundleKeys.KEY_GAMIFICATION)),
        autopilot = decodeAutopilotPreferences(json.requiredObject(BackupBundleKeys.KEY_AUTOPILOT)),
        weeklyCheckIn = decodeWeeklyCheckInPreferences(json.requiredObject(BackupBundleKeys.KEY_WEEKLY_CHECK_IN)),
        advisorHistoryJson = json.getString(BackupBundleKeys.KEY_ADVISOR_HISTORY_JSON),
        goalPsychology = decodeGoalPsychologyPreferences(json.requiredObject(BackupBundleKeys.KEY_GOAL_PSYCHOLOGY)),
        user = decodeUserPreferences(json.requiredObject(BackupBundleKeys.KEY_USER)),
        calendar = decodeCalendarPreferences(json.requiredObject(BackupBundleKeys.KEY_CALENDAR)),
        personalDebt = decodePersonalDebtPreferences(json.requiredObject(BackupBundleKeys.KEY_PERSONAL_DEBT)),
    )

private fun decodeVoicePreferences(json: JSONObject): BackupVoicePreferences =
    BackupVoicePreferences(
        enabled = json.getBoolean(BackupBundleKeys.KEY_ENABLED),
        reportHour = json.getInt(BackupBundleKeys.KEY_REPORT_HOUR),
        reportMinute = json.getInt(BackupBundleKeys.KEY_REPORT_MINUTE),
        language = json.getString(BackupBundleKeys.KEY_LANGUAGE),
        gender = json.getString(BackupBundleKeys.KEY_GENDER),
        forceInSilentMode = json.getBoolean(BackupBundleKeys.KEY_FORCE_IN_SILENT_MODE),
    )

private fun decodePrivacyPreferences(json: JSONObject): BackupPrivacyPreferences =
    BackupPrivacyPreferences(
        hideAmounts = json.getBoolean(BackupBundleKeys.KEY_HIDE_AMOUNTS),
        hideOnWidget = json.getBoolean(BackupBundleKeys.KEY_HIDE_ON_WIDGET),
    )

private fun decodeGamificationPreferences(json: JSONObject): BackupGamificationPreferences =
    BackupGamificationPreferences(
        streakCount = json.getInt(BackupBundleKeys.KEY_STREAK_COUNT),
        lastPaymentIsoDate = json.optionalString(BackupBundleKeys.KEY_LAST_PAYMENT_ISO_DATE),
        unlockedBadges = decodeStrings(json.getJSONArray(BackupBundleKeys.KEY_UNLOCKED_BADGES)),
        lastWinMessage = json.optionalString(BackupBundleKeys.KEY_LAST_WIN_MESSAGE),
    )

private fun decodeAutopilotPreferences(json: JSONObject): BackupAutopilotPreferences =
    BackupAutopilotPreferences(
        enabled = json.getBoolean(BackupBundleKeys.KEY_ENABLED),
        dailyAmountCents = json.getLong(BackupBundleKeys.KEY_DAILY_AMOUNT_CENTS),
        strategy = json.getString(BackupBundleKeys.KEY_STRATEGY),
        reminderHour = json.getInt(BackupBundleKeys.KEY_REMINDER_HOUR),
        reminderMinute = json.getInt(BackupBundleKeys.KEY_REMINDER_MINUTE),
        roundPaymentsToTen = json.getBoolean(BackupBundleKeys.KEY_ROUND_PAYMENTS_TO_TEN),
    )

private fun decodeWeeklyCheckInPreferences(json: JSONObject): BackupWeeklyCheckInPreferences =
    BackupWeeklyCheckInPreferences(
        enabled = json.getBoolean(BackupBundleKeys.KEY_ENABLED),
        hour = json.getInt(BackupBundleKeys.KEY_HOUR),
    )

private fun decodeGoalPsychologyPreferences(json: JSONObject): BackupGoalPsychologyPreferences =
    BackupGoalPsychologyPreferences(
        psychotype = json.optionalString(BackupBundleKeys.KEY_PSYCHOTYPE),
        psychotypeAnswersJson = json.getString(BackupBundleKeys.KEY_PSYCHOTYPE_ANSWERS_JSON),
        psychotypeTestCompleted = json.getBoolean(BackupBundleKeys.KEY_PSYCHOTYPE_TEST_COMPLETED),
        selectedFearIds = decodeStrings(json.getJSONArray(BackupBundleKeys.KEY_SELECTED_FEAR_IDS)),
        wordPowerEnabled = json.getBoolean(BackupBundleKeys.KEY_WORD_POWER_ENABLED),
        personalMotivation = json.getString(BackupBundleKeys.KEY_PERSONAL_MOTIVATION),
        paydayDayOfMonth = json.getInt(BackupBundleKeys.KEY_PAYDAY_DAY_OF_MONTH),
        payoffStrategy = json.getString(BackupBundleKeys.KEY_PAYOFF_STRATEGY),
        weeklyChecklistJson = json.getString(BackupBundleKeys.KEY_WEEKLY_CHECKLIST_JSON),
        activeChallengesJson = json.getString(BackupBundleKeys.KEY_ACTIVE_CHALLENGES_JSON),
        goalBadges = decodeStrings(json.getJSONArray(BackupBundleKeys.KEY_GOAL_BADGES)),
    )

private fun decodeUserPreferences(json: JSONObject): BackupUserPreferences =
    BackupUserPreferences(
        displayName = json.getString(BackupBundleKeys.KEY_DISPLAY_NAME),
        gender = json.getString(BackupBundleKeys.KEY_GENDER),
        age = json.optionalInt(BackupBundleKeys.KEY_AGE),
        customFear = json.getString(BackupBundleKeys.KEY_CUSTOM_FEAR),
        goalText = json.getString(BackupBundleKeys.KEY_GOAL_TEXT),
        emotion = json.optionalString(BackupBundleKeys.KEY_EMOTION),
        priority = json.getString(BackupBundleKeys.KEY_PRIORITY),
        onboardingCompleted = json.getBoolean(BackupBundleKeys.KEY_ONBOARDING_COMPLETED),
    )

private fun decodeCalendarPreferences(json: JSONObject): BackupCalendarPreferences =
    BackupCalendarPreferences(
        autoSyncEnabled = json.getBoolean(BackupBundleKeys.KEY_AUTO_SYNC_ENABLED),
        remindOneDayBefore = json.getBoolean(BackupBundleKeys.KEY_REMIND_ONE_DAY_BEFORE),
        remindThreeDaysBefore = json.getBoolean(BackupBundleKeys.KEY_REMIND_THREE_DAYS_BEFORE),
        remindOnDueDay = json.getBoolean(BackupBundleKeys.KEY_REMIND_ON_DUE_DAY),
        useDebtsCalendar = json.getBoolean(BackupBundleKeys.KEY_USE_DEBTS_CALENDAR),
    )

private fun decodePersonalDebtPreferences(json: JSONObject): BackupPersonalDebtPreferences =
    BackupPersonalDebtPreferences(
        debtNotificationsEnabled = json.getBoolean(BackupBundleKeys.KEY_DEBT_NOTIFICATIONS_ENABLED),
        clientNotificationsEnabled = json.optBoolean(BackupBundleKeys.KEY_CLIENT_NOTIFICATIONS_ENABLED, true),
        debtAdvanceRemind1Day = json.getBoolean(BackupBundleKeys.KEY_DEBT_ADVANCE_REMIND_1_DAY),
        debtAdvanceRemind3Days = json.getBoolean(BackupBundleKeys.KEY_DEBT_ADVANCE_REMIND_3_DAYS),
        debtAutoMessageEnabled = json.getBoolean(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_ENABLED),
        debtAutoMessageSms = json.getBoolean(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_SMS),
        debtAutoMessageWhatsapp = json.getBoolean(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_WHATSAPP),
        debtAutoMessageTelegram = json.getBoolean(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_TELEGRAM),
        debtAutoMessageEmail = json.getBoolean(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_EMAIL),
        debtDirectSmsEnabled = json.getBoolean(BackupBundleKeys.KEY_DEBT_DIRECT_SMS_ENABLED),
        reminderHour = json.optInt(BackupBundleKeys.KEY_DEBT_REMINDER_HOUR, 9).coerceIn(0, 23),
        reminderMinute = json.optInt(BackupBundleKeys.KEY_DEBT_REMINDER_MINUTE, 0).coerceIn(0, 59),
    )

internal fun decodeVisionImage(json: JSONObject): BackupVisionImage =
    BackupVisionImage(
        fileName = json.getString(BackupBundleKeys.KEY_FILE_NAME),
        mimeType = json.getString(BackupBundleKeys.KEY_MIME_TYPE),
        base64Data = json.getString(BackupBundleKeys.KEY_BASE64_DATA),
    )

private fun decodeStrings(array: JSONArray): Set<String> =
    buildSet {
        for (index in 0 until array.length()) {
            add(array.getString(index))
        }
    }


internal fun <T> BackupBundleCodec.decodeArray(
    parent: JSONObject,
    key: String,
    decode: (JSONObject) -> T,
): List<T> {
    val array = parent.getJSONArray(key)
    if (array.length() > maxRecordCount) {
        throw BackupValidationException(
            "Backup field $key exceeds maximum record count of $maxRecordCount",
        )
    }
    return buildList {
        for (index in 0 until array.length()) {
            add(decode(array.getJSONObject(index)))
        }
    }
}

internal fun <T> BackupBundleCodec.decodeOptionalArray(
    parent: JSONObject,
    key: String,
    decode: (JSONObject) -> T,
): List<T> = if (parent.has(key) && !parent.isNull(key)) {
    decodeArray(parent, key, decode)
} else {
    emptyList()
}


internal fun JSONObject.requiredObject(key: String): JSONObject =
    optJSONObject(key) ?: throw BackupFormatException("Backup field \"$key\" must be an object")

internal fun JSONObject.optionalObject(key: String): JSONObject? =
    if (has(key) && !isNull(key)) {
        optJSONObject(key)
            ?: throw BackupFormatException("Backup field \"$key\" must be an object")
    } else {
        null
    }

internal fun JSONObject.optionalString(key: String): String? =
    if (has(key) && !isNull(key)) getString(key) else null

internal fun JSONObject.optionalLong(key: String): Long? =
    if (has(key) && !isNull(key)) getLong(key) else null

internal fun JSONObject.optionalInt(key: String): Int? =
    if (has(key) && !isNull(key)) getInt(key) else null


internal fun decodeClient(json: JSONObject): BackupClient =
    BackupClient(
        syncId = json.getString(BackupBundleKeys.KEY_SYNC_ID),
        name = json.getString(BackupBundleKeys.KEY_NAME),
        phone = json.optString(BackupBundleKeys.KEY_PHONE, ""),
        company = json.optString(BackupBundleKeys.KEY_COMPANY, ""),
        email = json.optionalString(BackupBundleKeys.KEY_EMAIL),
        lastMeetingAtEpochMillis = json.optionalLong(BackupBundleKeys.KEY_LAST_MEETING_AT),
        note = json.optString(BackupBundleKeys.KEY_NOTE, ""),
        createdAtEpochMillis = json.getLong(BackupBundleKeys.KEY_CREATED_AT),
        syncUpdatedAtEpochMillis = json.getLong(BackupBundleKeys.KEY_SYNC_UPDATED_AT),
        deleted = json.optBoolean(BackupBundleKeys.KEY_DELETED, false),
        mode = json.optMode(default = BackupBundleKeys.MODE_PROFESSIONAL),
        creditLimitCents = json.optionalLong(BackupBundleKeys.KEY_CREDIT_LIMIT_CENTS),
    )


internal fun JSONObject.optMode(default: String = BackupBundleKeys.MODE_PERSONAL): String {
    if (!has(BackupBundleKeys.KEY_MODE)) return default
    return if (optString(BackupBundleKeys.KEY_MODE) == BackupBundleKeys.MODE_PROFESSIONAL) BackupBundleKeys.MODE_PROFESSIONAL else BackupBundleKeys.MODE_PERSONAL
}

