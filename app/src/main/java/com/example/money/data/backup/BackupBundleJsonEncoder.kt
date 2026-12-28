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


internal fun encodeRoot(bundle: BackupBundle, includeContentHash: Boolean): JSONObject =
    JSONObject().apply {
        put(
            BackupBundleKeys.KEY_MANIFEST,
            encodeManifest(
                bundle.manifest,
                includeContentHash = includeContentHash,
            ),
        )
        put(BackupBundleKeys.KEY_DATA, encodeData(bundle))
        bundle.visionImage?.let { put(BackupBundleKeys.KEY_VISION_IMAGE, encodeVisionImage(it)) }
    }

private fun encodeManifest(manifest: BackupManifest, includeContentHash: Boolean): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_FORMAT_VERSION, manifest.formatVersion)
        put(BackupBundleKeys.KEY_CREATED_AT, manifest.createdAtEpochMillis)
        put(BackupBundleKeys.KEY_APP_VERSION, manifest.appVersionName)
        put(BackupBundleKeys.KEY_RECORD_COUNTS, encodeCounts(manifest.recordCounts))
        if (includeContentHash) {
            put(BackupBundleKeys.KEY_CONTENT_SHA256, manifest.contentSha256)
        }
    }

private fun encodeCounts(counts: BackupRecordCounts): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_GOALS, counts.goals)
        put(BackupBundleKeys.KEY_DEBTORS, counts.debtors)
        put(BackupBundleKeys.KEY_DEBT_PAYMENTS, counts.debtPayments)
        put(BackupBundleKeys.KEY_TRANSFERS, counts.transfers)
        put(BackupBundleKeys.KEY_EXPENSES, counts.expenses)
        put(BackupBundleKeys.KEY_LUCK_DIARY_ENTRIES, counts.luckDiaryEntries)
        if (counts.goalActions > 0) put(BackupBundleKeys.KEY_GOAL_ACTIONS, counts.goalActions)
        if (counts.notes > 0) put(BackupBundleKeys.KEY_NOTES, counts.notes)
        if (counts.noteLines > 0) put(BackupBundleKeys.KEY_NOTE_LINES, counts.noteLines)
        if (counts.clients > 0) put(BackupBundleKeys.KEY_CLIENTS, counts.clients)
        if (counts.debtAdvances > 0) put(BackupBundleKeys.KEY_DEBT_ADVANCES, counts.debtAdvances)
        put(BackupBundleKeys.KEY_TOTAL, counts.total)
    }

private fun encodeData(bundle: BackupBundle): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_GOALS, encodeArray(bundle.goals, ::encodeGoal))
        put(BackupBundleKeys.KEY_DEBTORS, encodeArray(bundle.debtors, ::encodeDebtor))
        put(BackupBundleKeys.KEY_DEBT_PAYMENTS, encodeArray(bundle.debtPayments, ::encodeDebtPayment))
        put(BackupBundleKeys.KEY_TRANSFERS, encodeArray(bundle.transfers, ::encodeTransfer))
        put(BackupBundleKeys.KEY_EXPENSES, encodeArray(bundle.expenses, ::encodeExpense))
        put(BackupBundleKeys.KEY_LUCK_DIARY_ENTRIES, encodeArray(bundle.luckDiaryEntries, ::encodeLuckDiaryEntry))
        if (bundle.goalActions.isNotEmpty()) {
            put(BackupBundleKeys.KEY_GOAL_ACTIONS, encodeArray(bundle.goalActions, ::encodeGoalAction))
        }
        if (bundle.notes.isNotEmpty()) {
            put(BackupBundleKeys.KEY_NOTES, encodeArray(bundle.notes, ::encodeNote))
        }
        if (bundle.noteLines.isNotEmpty()) {
            put(BackupBundleKeys.KEY_NOTE_LINES, encodeArray(bundle.noteLines, ::encodeNoteLine))
        }
        if (bundle.clients.isNotEmpty()) {
            put(BackupBundleKeys.KEY_CLIENTS, encodeArray(bundle.clients, ::encodeClient))
        }
        if (bundle.debtAdvances.isNotEmpty()) {
            put(BackupBundleKeys.KEY_DEBT_ADVANCES, encodeArray(bundle.debtAdvances, ::encodeDebtAdvance))
        }
        put(BackupBundleKeys.KEY_PREFERENCES, encodePreferences(bundle.preferences))
    }

private fun encodeGoal(goal: BackupGoal): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, goal.syncId)
        put(BackupBundleKeys.KEY_NAME, goal.name)
        put(BackupBundleKeys.KEY_TARGET_AMOUNT_CENTS, goal.targetAmountCents)
        put(BackupBundleKeys.KEY_CURRENT_AMOUNT_CENTS, goal.currentAmountCents)
        put(BackupBundleKeys.KEY_CURRENCY, goal.currency)
        put(BackupBundleKeys.KEY_UPDATED_AT, goal.updatedAtEpochMillis)
        putOptional(BackupBundleKeys.KEY_DEADLINE, goal.deadlineEpochMillis)
        if (goal.kind.isNotBlank() && goal.kind != BackupBundleKeys.DEFAULT_GOAL_KIND) {
            put(BackupBundleKeys.KEY_KIND, goal.kind)
        }
        putMode(goal.mode)
        put(BackupBundleKeys.KEY_LOGICAL_CLOCK, goal.logicalClock)
        put(BackupBundleKeys.KEY_ORIGIN_DEVICE_ID, goal.originDeviceId)
    }

private fun encodeGoalAction(action: BackupGoalAction): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, action.syncId)
        put(BackupBundleKeys.KEY_GOAL_SYNC_ID, action.goalSyncId)
        put(BackupBundleKeys.KEY_TITLE, action.title)
        put(BackupBundleKeys.KEY_COMPLETED, action.completed)
        put(BackupBundleKeys.KEY_SORT_ORDER, action.sortOrder)
        put(BackupBundleKeys.KEY_OCCURRED_AT, action.occurredAtEpochMillis)
        put(BackupBundleKeys.KEY_UPDATED_AT, action.updatedAtEpochMillis)
    }

private fun encodeNote(note: BackupNote): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, note.syncId)
        put(BackupBundleKeys.KEY_TITLE, note.title)
        put(BackupBundleKeys.KEY_KIND, note.kind)
        put(BackupBundleKeys.KEY_BODY, note.body)
        put(BackupBundleKeys.KEY_MARK, note.mark)
        put(BackupBundleKeys.KEY_CLOSED, note.closed)
        put(BackupBundleKeys.KEY_CREATED_AT, note.createdAtEpochMillis)
        put(BackupBundleKeys.KEY_UPDATED_AT, note.updatedAtEpochMillis)
        putMode(note.mode)
        if (note.pinned) put(BackupBundleKeys.KEY_PINNED, true)
    }

private fun encodeNoteLine(line: BackupNoteLine): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, line.syncId)
        put(BackupBundleKeys.KEY_NOTE_SYNC_ID, line.noteSyncId)
        put(BackupBundleKeys.KEY_LABEL, line.label)
        put(BackupBundleKeys.KEY_AMOUNT_CENTS, line.amountCents)
        put(BackupBundleKeys.KEY_SORT_ORDER, line.sortOrder)
        put(BackupBundleKeys.KEY_OCCURRED_AT, line.occurredAtEpochMillis)
        put(BackupBundleKeys.KEY_UPDATED_AT, line.updatedAtEpochMillis)
    }

private fun encodeDebtor(debtor: BackupDebtor): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, debtor.syncId)
        put(BackupBundleKeys.KEY_NAME, debtor.name)
        put(BackupBundleKeys.KEY_TARGET_AMOUNT_CENTS, debtor.targetAmountCents)
        put(BackupBundleKeys.KEY_CURRENT_AMOUNT_CENTS, debtor.currentAmountCents)
        put(BackupBundleKeys.KEY_CURRENCY, debtor.currency)
        put(BackupBundleKeys.KEY_STATUS, debtor.status)
        put(BackupBundleKeys.KEY_DEBT_TYPE, debtor.debtType)
        put(BackupBundleKeys.KEY_AFFECTS_BALANCE, debtor.affectsBalance)
        put(BackupBundleKeys.KEY_NOTE, debtor.note)
        put(BackupBundleKeys.KEY_DATE_GIVEN, debtor.dateGivenEpochMillis)
        put(BackupBundleKeys.KEY_DATE_DUE, debtor.dateDueEpochMillis)
        put(BackupBundleKeys.KEY_LOAN_CATEGORY, debtor.loanCategory)
        put(BackupBundleKeys.KEY_INTEREST_RATE_BPS, debtor.interestRateBps)
        put(BackupBundleKeys.KEY_PHONE, debtor.phone)
        put(BackupBundleKeys.KEY_EMAIL, debtor.email)
        putMode(debtor.mode)
        putOptional(BackupBundleKeys.KEY_CLIENT_SYNC_ID, debtor.clientSyncId)
        put(BackupBundleKeys.KEY_LOGICAL_CLOCK, debtor.logicalClock)
        put(BackupBundleKeys.KEY_ORIGIN_DEVICE_ID, debtor.originDeviceId)
    }

private fun encodeDebtAdvance(advance: com.example.money.domain.backup.BackupDebtAdvance): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, advance.syncId)
        put(BackupBundleKeys.KEY_DEBTOR_SYNC_ID, advance.debtorSyncId)
        put(BackupBundleKeys.KEY_AMOUNT_CENTS, advance.amountCents)
        put(BackupBundleKeys.KEY_CURRENCY, advance.currency)
        put(BackupBundleKeys.KEY_GIVEN_AT, advance.givenAtEpochMillis)
        put(BackupBundleKeys.KEY_NOTE, advance.note)
        put(BackupBundleKeys.KEY_UPDATED_AT, advance.updatedAtEpochMillis)
        putMode(advance.mode)
    }

private fun encodeDebtPayment(payment: BackupDebtPayment): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, payment.syncId)
        put(BackupBundleKeys.KEY_DEBTOR_SYNC_ID, payment.debtorSyncId)
        put(BackupBundleKeys.KEY_AMOUNT_CENTS, payment.amountCents)
        put(BackupBundleKeys.KEY_CURRENCY, payment.currency)
        put(BackupBundleKeys.KEY_PAID_AT, payment.paidAtEpochMillis)
        put(BackupBundleKeys.KEY_AFFECTS_BALANCE, payment.affectsBalance)
        putMode(payment.mode)
    }

private fun encodeTransfer(transfer: BackupTransfer): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, transfer.syncId)
        put(BackupBundleKeys.KEY_AMOUNT, transfer.amount)
        put(BackupBundleKeys.KEY_DATE, transfer.dateEpochMillis)
        put(BackupBundleKeys.KEY_IS_CONFIRMED, transfer.isConfirmed)
        putOptional(BackupBundleKeys.KEY_GOAL_SYNC_ID, transfer.goalSyncId)
        putOptional(BackupBundleKeys.KEY_DEBTOR_SYNC_ID, transfer.debtorSyncId)
        putOptional(BackupBundleKeys.KEY_DEBT_PAYMENT_SYNC_ID, transfer.debtPaymentSyncId)
        put(BackupBundleKeys.KEY_NOTE, transfer.note)
        putMode(transfer.mode)
    }

private fun encodeExpense(expense: BackupExpense): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, expense.syncId)
        put(BackupBundleKeys.KEY_AMOUNT, expense.amount)
        put(BackupBundleKeys.KEY_CATEGORY, expense.category)
        put(BackupBundleKeys.KEY_DATE, expense.dateEpochMillis)
        put(BackupBundleKeys.KEY_NOTE, expense.note)
        put(BackupBundleKeys.KEY_IS_CONFIRMED, expense.isConfirmed)
        putOptional(BackupBundleKeys.KEY_DEBTOR_SYNC_ID, expense.debtorSyncId)
        putOptional(BackupBundleKeys.KEY_DEBT_PAYMENT_SYNC_ID, expense.debtPaymentSyncId)
        putOptional(BackupBundleKeys.KEY_GOAL_SYNC_ID, expense.goalSyncId)
        putMode(expense.mode)
    }

private fun encodeLuckDiaryEntry(entry: BackupLuckDiaryEntry): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, entry.syncId)
        put(BackupBundleKeys.KEY_ENTRY_DATE, entry.entryDateEpochMillis)
        put(BackupBundleKeys.KEY_NOTE, entry.note)
        putOptional(BackupBundleKeys.KEY_AMOUNT_CENTS, entry.amountCents)
        put(BackupBundleKeys.KEY_CATEGORY, entry.category)
        put(BackupBundleKeys.KEY_CREATED_AT, entry.createdAtEpochMillis)
    }

private fun encodePreferences(preferences: BackupPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_APP_LANGUAGE, preferences.appLanguage)
        put(BackupBundleKeys.KEY_CURRENCY_REGION, preferences.currencyRegion)
        put(BackupBundleKeys.KEY_WELCOME_SEEN, preferences.welcomeSeen)
        put(BackupBundleKeys.KEY_VOICE, encodeVoicePreferences(preferences.voice))
        put(BackupBundleKeys.KEY_PRIVACY, encodePrivacyPreferences(preferences.privacy))
        put(BackupBundleKeys.KEY_GAMIFICATION, encodeGamificationPreferences(preferences.gamification))
        put(BackupBundleKeys.KEY_AUTOPILOT, encodeAutopilotPreferences(preferences.autopilot))
        put(BackupBundleKeys.KEY_WEEKLY_CHECK_IN, encodeWeeklyCheckInPreferences(preferences.weeklyCheckIn))
        put(BackupBundleKeys.KEY_ADVISOR_HISTORY_JSON, preferences.advisorHistoryJson)
        put(BackupBundleKeys.KEY_GOAL_PSYCHOLOGY, encodeGoalPsychologyPreferences(preferences.goalPsychology))
        put(BackupBundleKeys.KEY_USER, encodeUserPreferences(preferences.user))
        put(BackupBundleKeys.KEY_CALENDAR, encodeCalendarPreferences(preferences.calendar))
        put(BackupBundleKeys.KEY_PERSONAL_DEBT, encodePersonalDebtPreferences(preferences.personalDebt))
    }

private fun encodeVoicePreferences(preferences: BackupVoicePreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_ENABLED, preferences.enabled)
        put(BackupBundleKeys.KEY_REPORT_HOUR, preferences.reportHour)
        put(BackupBundleKeys.KEY_REPORT_MINUTE, preferences.reportMinute)
        put(BackupBundleKeys.KEY_LANGUAGE, preferences.language)
        put(BackupBundleKeys.KEY_GENDER, preferences.gender)
        put(BackupBundleKeys.KEY_FORCE_IN_SILENT_MODE, preferences.forceInSilentMode)
    }

private fun encodePrivacyPreferences(preferences: BackupPrivacyPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_HIDE_AMOUNTS, preferences.hideAmounts)
        put(BackupBundleKeys.KEY_HIDE_ON_WIDGET, preferences.hideOnWidget)
    }

private fun encodeGamificationPreferences(preferences: BackupGamificationPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_STREAK_COUNT, preferences.streakCount)
        putOptional(BackupBundleKeys.KEY_LAST_PAYMENT_ISO_DATE, preferences.lastPaymentIsoDate)
        put(BackupBundleKeys.KEY_UNLOCKED_BADGES, encodeStrings(preferences.unlockedBadges))
        putOptional(BackupBundleKeys.KEY_LAST_WIN_MESSAGE, preferences.lastWinMessage)
    }

private fun encodeAutopilotPreferences(preferences: BackupAutopilotPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_ENABLED, preferences.enabled)
        put(BackupBundleKeys.KEY_DAILY_AMOUNT_CENTS, preferences.dailyAmountCents)
        put(BackupBundleKeys.KEY_STRATEGY, preferences.strategy)
        put(BackupBundleKeys.KEY_REMINDER_HOUR, preferences.reminderHour)
        put(BackupBundleKeys.KEY_REMINDER_MINUTE, preferences.reminderMinute)
        put(BackupBundleKeys.KEY_ROUND_PAYMENTS_TO_TEN, preferences.roundPaymentsToTen)
    }

private fun encodeWeeklyCheckInPreferences(preferences: BackupWeeklyCheckInPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_ENABLED, preferences.enabled)
        put(BackupBundleKeys.KEY_HOUR, preferences.hour)
    }

private fun encodeGoalPsychologyPreferences(
    preferences: BackupGoalPsychologyPreferences,
): JSONObject =
    JSONObject().apply {
        putOptional(BackupBundleKeys.KEY_PSYCHOTYPE, preferences.psychotype)
        put(BackupBundleKeys.KEY_PSYCHOTYPE_ANSWERS_JSON, preferences.psychotypeAnswersJson)
        put(BackupBundleKeys.KEY_PSYCHOTYPE_TEST_COMPLETED, preferences.psychotypeTestCompleted)
        put(BackupBundleKeys.KEY_SELECTED_FEAR_IDS, encodeStrings(preferences.selectedFearIds))
        put(BackupBundleKeys.KEY_WORD_POWER_ENABLED, preferences.wordPowerEnabled)
        put(BackupBundleKeys.KEY_PERSONAL_MOTIVATION, preferences.personalMotivation)
        put(BackupBundleKeys.KEY_PAYDAY_DAY_OF_MONTH, preferences.paydayDayOfMonth)
        put(BackupBundleKeys.KEY_PAYOFF_STRATEGY, preferences.payoffStrategy)
        put(BackupBundleKeys.KEY_WEEKLY_CHECKLIST_JSON, preferences.weeklyChecklistJson)
        put(BackupBundleKeys.KEY_ACTIVE_CHALLENGES_JSON, preferences.activeChallengesJson)
        put(BackupBundleKeys.KEY_GOAL_BADGES, encodeStrings(preferences.goalBadges))
    }

private fun encodeUserPreferences(preferences: BackupUserPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_DISPLAY_NAME, preferences.displayName)
        put(BackupBundleKeys.KEY_GENDER, preferences.gender)
        putOptional(BackupBundleKeys.KEY_AGE, preferences.age)
        put(BackupBundleKeys.KEY_CUSTOM_FEAR, preferences.customFear)
        put(BackupBundleKeys.KEY_GOAL_TEXT, preferences.goalText)
        putOptional(BackupBundleKeys.KEY_EMOTION, preferences.emotion)
        put(BackupBundleKeys.KEY_PRIORITY, preferences.priority)
        put(BackupBundleKeys.KEY_ONBOARDING_COMPLETED, preferences.onboardingCompleted)
    }

private fun encodeCalendarPreferences(preferences: BackupCalendarPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_AUTO_SYNC_ENABLED, preferences.autoSyncEnabled)
        put(BackupBundleKeys.KEY_REMIND_ONE_DAY_BEFORE, preferences.remindOneDayBefore)
        put(BackupBundleKeys.KEY_REMIND_THREE_DAYS_BEFORE, preferences.remindThreeDaysBefore)
        put(BackupBundleKeys.KEY_REMIND_ON_DUE_DAY, preferences.remindOnDueDay)
        put(BackupBundleKeys.KEY_USE_DEBTS_CALENDAR, preferences.useDebtsCalendar)
    }

private fun encodePersonalDebtPreferences(preferences: BackupPersonalDebtPreferences): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_DEBT_NOTIFICATIONS_ENABLED, preferences.debtNotificationsEnabled)
        put(BackupBundleKeys.KEY_CLIENT_NOTIFICATIONS_ENABLED, preferences.clientNotificationsEnabled)
        put(BackupBundleKeys.KEY_DEBT_ADVANCE_REMIND_1_DAY, preferences.debtAdvanceRemind1Day)
        put(BackupBundleKeys.KEY_DEBT_ADVANCE_REMIND_3_DAYS, preferences.debtAdvanceRemind3Days)
        put(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_ENABLED, preferences.debtAutoMessageEnabled)
        put(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_SMS, preferences.debtAutoMessageSms)
        put(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_WHATSAPP, preferences.debtAutoMessageWhatsapp)
        put(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_TELEGRAM, preferences.debtAutoMessageTelegram)
        put(BackupBundleKeys.KEY_DEBT_AUTO_MESSAGE_EMAIL, preferences.debtAutoMessageEmail)
        put(BackupBundleKeys.KEY_DEBT_DIRECT_SMS_ENABLED, preferences.debtDirectSmsEnabled)
        put(BackupBundleKeys.KEY_DEBT_REMINDER_HOUR, preferences.reminderHour)
        put(BackupBundleKeys.KEY_DEBT_REMINDER_MINUTE, preferences.reminderMinute)
    }

private fun encodeVisionImage(image: BackupVisionImage): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_FILE_NAME, image.fileName)
        put(BackupBundleKeys.KEY_MIME_TYPE, image.mimeType)
        put(BackupBundleKeys.KEY_BASE64_DATA, image.base64Data)
    }


private fun encodeStrings(values: Set<String>): JSONArray =
    JSONArray().apply {
        values.sorted().forEach(::put)
    }

private fun <T> encodeArray(values: List<T>, encode: (T) -> JSONObject): JSONArray =
    JSONArray().apply {
        values.forEach { put(encode(it)) }
    }


private fun encodeClient(client: BackupClient): JSONObject =
    JSONObject().apply {
        put(BackupBundleKeys.KEY_SYNC_ID, client.syncId)
        put(BackupBundleKeys.KEY_NAME, client.name)
        put(BackupBundleKeys.KEY_PHONE, client.phone)
        put(BackupBundleKeys.KEY_COMPANY, client.company)
        putOptional(BackupBundleKeys.KEY_EMAIL, client.email)
        putOptional(BackupBundleKeys.KEY_LAST_MEETING_AT, client.lastMeetingAtEpochMillis)
        put(BackupBundleKeys.KEY_NOTE, client.note)
        put(BackupBundleKeys.KEY_CREATED_AT, client.createdAtEpochMillis)
        put(BackupBundleKeys.KEY_SYNC_UPDATED_AT, client.syncUpdatedAtEpochMillis)
        put(BackupBundleKeys.KEY_DELETED, client.deleted)
        put(BackupBundleKeys.KEY_MODE, client.mode)
        putOptional(BackupBundleKeys.KEY_CREDIT_LIMIT_CENTS, client.creditLimitCents)
    }


private fun JSONObject.putMode(mode: String) {
    if (mode.isNotBlank() && mode != BackupBundleKeys.MODE_PERSONAL) {
        put(BackupBundleKeys.KEY_MODE, mode)
    }
}


private fun JSONObject.putOptional(key: String, value: Any?) {
    if (value != null) {
        put(key, value)
    }
}
