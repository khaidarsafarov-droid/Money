package com.example.money.data.backup

import com.example.money.domain.backup.BackupAutopilotPreferences
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupCalendarPreferences
import com.example.money.domain.backup.BackupClient
import com.example.money.domain.backup.BackupDebtAdvance
import com.example.money.domain.backup.BackupDebtPayment
import com.example.money.domain.backup.BackupDebtor
import com.example.money.domain.backup.BackupFormatException
import com.example.money.domain.backup.BackupGamificationPreferences
import com.example.money.domain.backup.BackupGoal
import com.example.money.domain.backup.BackupGoalPsychologyPreferences
import com.example.money.domain.backup.BackupManifest
import com.example.money.domain.backup.BackupNote
import com.example.money.domain.backup.BackupNoteLine
import com.example.money.domain.backup.BackupPersonalDebtPreferences
import com.example.money.domain.backup.BackupPreferences
import com.example.money.domain.backup.BackupPrivacyPreferences
import com.example.money.domain.backup.BackupTransfer
import com.example.money.domain.backup.BackupRecordCounts
import com.example.money.domain.backup.BackupUserPreferences
import com.example.money.domain.backup.BackupVoicePreferences
import com.example.money.domain.backup.BackupWeeklyCheckInPreferences
import com.example.money.settings.AppLanguage
import com.example.money.settings.CurrencyRegion
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Converts an iOS Money-Apple JSON backup (MoneyBackupBundle) into a canonical
 * Android [BackupBundle] so it can be previewed and restored via [BackupImporter].
 */
object IosBackupBundleAdapter {

    fun isIosBackupJson(root: JSONObject): Boolean {
        if (root.has(BackupBundleKeys.KEY_MANIFEST)) return false
        return root.has("schemaVersion") &&
            (root.has("debtors") || root.has("goals") || root.has("clients") || root.has("notes"))
    }

    fun decode(bytes: ByteArray, codec: BackupBundleCodec = BackupBundleCodec()): BackupBundle {
        if (bytes.isEmpty()) {
            throw BackupFormatException("iOS backup file is empty")
        }
        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF").trim()
        val root = try {
            val tokener = JSONTokener(text)
            val value = tokener.nextValue() as? JSONObject
                ?: throw BackupFormatException("iOS backup root must be a JSON object")
            if (tokener.nextClean() != '\u0000') {
                throw BackupFormatException("iOS backup contains trailing content")
            }
            value
        } catch (error: BackupFormatException) {
            throw error
        } catch (error: Exception) {
            throw BackupFormatException("Invalid iOS backup JSON", error)
        }
        if (!isIosBackupJson(root)) {
            throw BackupFormatException("JSON document is not an iOS MoneyBackupBundle")
        }
        return convert(root, codec)
    }

    fun convert(root: JSONObject, codec: BackupBundleCodec = BackupBundleCodec()): BackupBundle {
        val now = System.currentTimeMillis()
        val exportedAt = root.optIsoOrEpochMillis("exportedAt") ?: now
        val appVersion = root.optString("appVersion").ifBlank { "1.0.0-ios" }
        val settingsJson = root.optJSONObject("settings")
        val defaultCurrency = normalizeCurrency(settingsJson?.optString("defaultCurrency").orEmpty(), "TJS")

        val clients = mutableListOf<BackupClient>()
        val activeClientIds = mutableSetOf<String>()
        root.optJSONArray("clients")?.forEachObject { clientJson ->
            if (clientJson.hasActiveDeletedAt()) return@forEachObject
            val syncId = clientJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
            if (!activeClientIds.add(syncId)) return@forEachObject
            val createdAt = clientJson.optIsoOrEpochMillis("createdAt") ?: exportedAt
            val creditLimit = if (clientJson.has("creditLimitCents") && !clientJson.isNull("creditLimitCents")) {
                clientJson.optLong("creditLimitCents")
            } else {
                null
            }
            clients += BackupClient(
                syncId = syncId,
                name = clientJson.optString("name").trim().ifBlank { "Client" },
                phone = clientJson.optString("phone"),
                company = clientJson.optString("company"),
                email = clientJson.optString("email").takeIf { it.isNotBlank() },
                lastMeetingAtEpochMillis = null,
                note = clientJson.optString("note"),
                createdAtEpochMillis = createdAt,
                syncUpdatedAtEpochMillis = createdAt,
                deleted = false,
                mode = "PROFESSIONAL",
                creditLimitCents = creditLimit,
            )
        }

        val debtors = mutableListOf<BackupDebtor>()
        val debtPayments = mutableListOf<BackupDebtPayment>()
        val debtAdvances = mutableListOf<BackupDebtAdvance>()
        val transfers = mutableListOf<BackupTransfer>()
        val seenDebtorIds = mutableSetOf<String>()
        val seenPaymentIds = mutableSetOf<String>()
        val seenAdvanceIds = mutableSetOf<String>()
        val seenTransferIds = mutableSetOf<String>()

        root.optJSONArray("debtors")?.forEachObject { debtorJson ->
            if (debtorJson.hasActiveDeletedAt()) return@forEachObject
            val debtorSyncId = debtorJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
            if (!seenDebtorIds.add(debtorSyncId)) return@forEachObject
            val mode = normalizeMode(debtorJson.optString("mode"))
            val currency = normalizeCurrency(debtorJson.optString("currency"), defaultCurrency)
            val dateGiven = debtorJson.optIsoOrEpochMillis("dateGiven") ?: exportedAt
            val dateDue = debtorJson.optIsoOrEpochMillis("dateDue") ?: dateGiven
            val rawClientId = debtorJson.optString("clientId").trim().takeIf { it.isNotEmpty() && it != "null" }
            val clientSyncId = rawClientId?.takeIf { it in activeClientIds }

            debtors += BackupDebtor(
                syncId = debtorSyncId,
                name = debtorJson.optString("name").trim().ifBlank { "Debt" },
                targetAmountCents = debtorJson.optLong("targetAmountCents", 0L).coerceAtLeast(0L),
                currentAmountCents = debtorJson.optLong("currentAmountCents", 0L).coerceAtLeast(0L),
                currency = currency,
                status = normalizeStatus(debtorJson.optString("status")),
                debtType = normalizeDebtType(debtorJson.optString("debtType")),
                affectsBalance = false,
                note = debtorJson.optString("note"),
                dateGivenEpochMillis = dateGiven,
                dateDueEpochMillis = dateDue,
                loanCategory = normalizeLoanCategory(debtorJson.optString("loanCategory")),
                interestRateBps = 0,
                phone = debtorJson.optString("phone"),
                email = debtorJson.optString("email"),
                mode = mode,
                clientSyncId = clientSyncId,
                logicalClock = 0L,
                originDeviceId = "",
            )

            debtorJson.optJSONArray("paymentHistory")?.forEachObject { payJson ->
                val payId = payJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                if (!seenPaymentIds.add(payId)) return@forEachObject
                val payAmountCents = payJson.optLong("amountCents", 0L).coerceAtLeast(0L)
                val paidAt = payJson.optIsoOrEpochMillis("paidAt") ?: exportedAt
                debtPayments += BackupDebtPayment(
                    syncId = payId,
                    debtorSyncId = debtorSyncId,
                    amountCents = payAmountCents,
                    currency = normalizeCurrency(payJson.optString("currency"), currency),
                    paidAtEpochMillis = paidAt,
                    affectsBalance = false,
                    mode = mode,
                )
                val payNote = payJson.optString("note").trim()
                if (payNote.isNotEmpty()) {
                    val noteTransferId = "ios-pay-note-$payId"
                    if (seenTransferIds.add(noteTransferId)) {
                        transfers += BackupTransfer(
                            syncId = noteTransferId,
                            amount = payAmountCents / 100.0,
                            dateEpochMillis = paidAt,
                            isConfirmed = true,
                            goalSyncId = null,
                            debtorSyncId = debtorSyncId,
                            debtPaymentSyncId = payId,
                            note = payNote,
                            mode = mode,
                        )
                    }
                }
            }

            debtorJson.optJSONArray("advances")?.forEachObject { advJson ->
                val advId = advJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                if (!seenAdvanceIds.add(advId)) return@forEachObject
                val givenAt = advJson.optIsoOrEpochMillis("givenAt") ?: dateGiven
                debtAdvances += BackupDebtAdvance(
                    syncId = advId,
                    debtorSyncId = debtorSyncId,
                    amountCents = advJson.optLong("amountCents", 0L).coerceAtLeast(0L),
                    currency = normalizeCurrency(advJson.optString("currency"), currency),
                    givenAtEpochMillis = givenAt,
                    note = advJson.optString("note"),
                    updatedAtEpochMillis = givenAt,
                    mode = mode,
                )
            }
        }

        val goals = mutableListOf<BackupGoal>()
        val seenGoalIds = mutableSetOf<String>()
        root.optJSONArray("goals")?.forEachObject { goalJson ->
            if (goalJson.hasActiveDeletedAt()) return@forEachObject
            val goalSyncId = goalJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
            if (!seenGoalIds.add(goalSyncId)) return@forEachObject
            val goalMode = normalizeMode(goalJson.optString("mode"))
            val goalUpdatedAt = goalJson.optIsoOrEpochMillis("updatedAt") ?: exportedAt
            goals += BackupGoal(
                syncId = goalSyncId,
                name = goalJson.optString("name").trim().ifBlank { "Goal" },
                targetAmountCents = goalJson.optLong("targetAmountCents", 0L).coerceAtLeast(0L),
                currentAmountCents = goalJson.optLong("currentAmountCents", 0L).coerceAtLeast(0L),
                currency = normalizeCurrency(goalJson.optString("currency"), defaultCurrency),
                updatedAtEpochMillis = goalUpdatedAt,
                deadlineEpochMillis = goalJson.optIsoOrEpochMillis("deadline"),
                kind = goalJson.optString("kind").ifBlank { "MONEY" },
                mode = goalMode,
                logicalClock = 0L,
                originDeviceId = "",
            )
            goalJson.optJSONArray("contributions")?.forEachObject { contribJson ->
                val contribId = contribJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                if (!seenTransferIds.add(contribId)) return@forEachObject
                val contribAmountCents = contribJson.optLong("amountCents", 0L).coerceAtLeast(0L)
                val contribDate = contribJson.optIsoOrEpochMillis("date") ?: goalUpdatedAt
                transfers += BackupTransfer(
                    syncId = contribId,
                    amount = contribAmountCents / 100.0,
                    dateEpochMillis = contribDate,
                    isConfirmed = true,
                    goalSyncId = goalSyncId,
                    debtorSyncId = null,
                    debtPaymentSyncId = null,
                    note = contribJson.optString("note"),
                    mode = goalMode,
                )
            }
        }

        val notes = mutableListOf<BackupNote>()
        val noteLines = mutableListOf<BackupNoteLine>()
        val seenNoteIds = mutableSetOf<String>()
        val seenLineIds = mutableSetOf<String>()
        root.optJSONArray("notes")?.forEachObject { noteJson ->
            if (noteJson.hasActiveDeletedAt()) return@forEachObject
            val noteSyncId = noteJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
            if (!seenNoteIds.add(noteSyncId)) return@forEachObject
            val createdAt = noteJson.optIsoOrEpochMillis("createdAt") ?: exportedAt
            val updatedAt = noteJson.optIsoOrEpochMillis("updatedAt") ?: createdAt
            notes += BackupNote(
                syncId = noteSyncId,
                title = noteJson.optString("title"),
                kind = noteJson.optString("kind").ifBlank { "TEXT" },
                body = noteJson.optString("body"),
                mark = noteJson.optString("mark").ifBlank { "NONE" },
                closed = noteJson.optBoolean("archived", false),
                createdAtEpochMillis = createdAt,
                updatedAtEpochMillis = updatedAt,
                mode = normalizeMode(noteJson.optString("mode")),
                pinned = noteJson.optBoolean("pinned", false),
            )

            noteJson.optJSONArray("lines")?.forEachObject { lineJson ->
                val lineId = lineJson.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                if (!seenLineIds.add(lineId)) return@forEachObject
                noteLines += BackupNoteLine(
                    syncId = lineId,
                    noteSyncId = noteSyncId,
                    label = lineJson.optString("label"),
                    amountCents = lineJson.optLong("amountCents", 0L),
                    sortOrder = lineJson.optInt("sortOrder", 0),
                    occurredAtEpochMillis = createdAt,
                    updatedAtEpochMillis = updatedAt,
                )
            }
        }

        val preferences = buildPreferences(settingsJson, defaultCurrency)

        return codec.canonicalize(
            BackupBundle(
                manifest = BackupManifest(
                    formatVersion = BackupBundle.CURRENT_FORMAT_VERSION,
                    createdAtEpochMillis = exportedAt.coerceAtLeast(0L),
                    appVersionName = appVersion,
                    recordCounts = BackupRecordCounts.EMPTY,
                    contentSha256 = "",
                ),
                goals = goals,
                debtors = debtors,
                debtPayments = debtPayments,
                transfers = transfers,
                expenses = emptyList(),
                luckDiaryEntries = emptyList(),
                preferences = preferences,
                visionImage = null,
                goalActions = emptyList(),
                notes = notes,
                noteLines = noteLines,
                clients = clients,
                debtAdvances = debtAdvances,
            ),
        )
    }

    private fun buildPreferences(settings: JSONObject?, defaultCurrency: String): BackupPreferences {
        val language = AppLanguage.fromStored(settings?.optString("language")).name
        val currencyRegion = CurrencyRegion.fromCode(defaultCurrency).name
        val hideAmounts = settings?.optBoolean("hideAmounts", false) ?: false
        val remindersEnabled = settings?.optBoolean("remindersEnabled", true) ?: true
        val reminderHour = (settings?.optInt("reminderHour", 9) ?: 9).coerceIn(0, 23)

        return BackupPreferences(
            appLanguage = language,
            currencyRegion = currencyRegion,
            welcomeSeen = true,
            voice = BackupVoicePreferences(
                enabled = false,
                reportHour = 9,
                reportMinute = 0,
                language = "RU",
                gender = "FEMALE",
                forceInSilentMode = false,
            ),
            privacy = BackupPrivacyPreferences(
                hideAmounts = hideAmounts,
                hideOnWidget = hideAmounts,
            ),
            gamification = BackupGamificationPreferences(
                streakCount = 0,
                lastPaymentIsoDate = null,
                unlockedBadges = emptySet(),
                lastWinMessage = null,
            ),
            autopilot = BackupAutopilotPreferences(
                enabled = false,
                dailyAmountCents = 0L,
                strategy = "SNOWBALL",
                reminderHour = 9,
                reminderMinute = 0,
                roundPaymentsToTen = false,
            ),
            weeklyCheckIn = BackupWeeklyCheckInPreferences(
                enabled = false,
                hour = 10,
            ),
            advisorHistoryJson = "[]",
            goalPsychology = BackupGoalPsychologyPreferences(
                psychotype = null,
                psychotypeAnswersJson = "{}",
                psychotypeTestCompleted = false,
                selectedFearIds = emptySet(),
                wordPowerEnabled = false,
                personalMotivation = "",
                paydayDayOfMonth = 1,
                payoffStrategy = "SNOWBALL",
                weeklyChecklistJson = "[]",
                activeChallengesJson = "[]",
                goalBadges = emptySet(),
            ),
            user = BackupUserPreferences(
                displayName = "",
                gender = "UNSPECIFIED",
                age = null,
                customFear = "",
                goalText = "",
                emotion = null,
                priority = "DEBT_FREE",
                onboardingCompleted = true,
            ),
            calendar = BackupCalendarPreferences(
                autoSyncEnabled = false,
                remindOneDayBefore = true,
                remindThreeDaysBefore = false,
                remindOnDueDay = true,
                useDebtsCalendar = true,
            ),
            personalDebt = BackupPersonalDebtPreferences(
                debtNotificationsEnabled = remindersEnabled,
                debtAdvanceRemind1Day = true,
                debtAdvanceRemind3Days = false,
                debtAutoMessageEnabled = false,
                debtAutoMessageSms = false,
                debtAutoMessageWhatsapp = false,
                debtAutoMessageTelegram = false,
                debtAutoMessageEmail = false,
                debtDirectSmsEnabled = false,
                clientNotificationsEnabled = remindersEnabled,
                reminderHour = reminderHour,
                reminderMinute = 0,
            ),
        )
    }

    private fun JSONObject.hasActiveDeletedAt(): Boolean {
        if (!has("deletedAt") || isNull("deletedAt")) return false
        val value = opt("deletedAt") ?: return false
        return value.toString().isNotBlank() && value.toString() != "null"
    }

    private fun JSONObject.optIsoOrEpochMillis(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) ?: return null
        return when (raw) {
            is Number -> {
                val value = raw.toLong()
                if (value in 1L..9_999_999_999L) value * 1000L else value
            }
            is String -> {
                val trimmed = raw.trim()
                if (trimmed.isEmpty() || trimmed == "null") return null
                runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
                    ?: runCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }.getOrNull()
                    ?: trimmed.toLongOrNull()
            }
            else -> null
        }
    }

    private inline fun JSONArray.forEachObject(block: (JSONObject) -> Unit) {
        for (i in 0 until length()) {
            val obj = optJSONObject(i) ?: continue
            block(obj)
        }
    }

    private fun normalizeCurrency(value: String, fallback: String): String {
        val trimmed = value.trim().uppercase()
        return if (trimmed.length == 3 && trimmed.all { it.isLetter() }) trimmed else fallback
    }

    private fun normalizeMode(value: String): String =
        if (value.equals("PROFESSIONAL", ignoreCase = true)) "PROFESSIONAL" else "PERSONAL"

    private fun normalizeStatus(value: String): String = when (value.trim().uppercase()) {
        "SETTLED", "COMPLETED", "PAID" -> "COMPLETED"
        else -> "ACTIVE"
    }

    private fun normalizeDebtType(value: String): String =
        if (value.equals("DEBTOR", ignoreCase = true)) "DEBTOR" else "CREDITOR"

    private fun normalizeLoanCategory(value: String): String = when (value.trim().uppercase()) {
        "CREDIT_CARD", "BANK" -> "CREDIT_CARD"
        "CONSUMER", "PERSONAL" -> "CONSUMER"
        "AUTO" -> "AUTO"
        "MORTGAGE" -> "MORTGAGE"
        "EDUCATION" -> "EDUCATION"
        "BUSINESS", "FAMILY", "OTHER" -> "OTHER"
        else -> "OTHER"
    }
}
