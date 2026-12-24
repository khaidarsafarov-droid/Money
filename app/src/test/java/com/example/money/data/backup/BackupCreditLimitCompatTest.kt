package com.example.money.data.backup

import com.example.money.domain.backup.BackupAutopilotPreferences
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupCalendarPreferences
import com.example.money.domain.backup.BackupClient
import com.example.money.domain.backup.BackupGamificationPreferences
import com.example.money.domain.backup.BackupGoalPsychologyPreferences
import com.example.money.domain.backup.BackupManifest
import com.example.money.domain.backup.BackupPersonalDebtPreferences
import com.example.money.domain.backup.BackupPreferences
import com.example.money.domain.backup.BackupPrivacyPreferences
import com.example.money.domain.backup.BackupRecordCounts
import com.example.money.domain.backup.BackupUserPreferences
import com.example.money.domain.backup.BackupVoicePreferences
import com.example.money.domain.backup.BackupWeeklyCheckInPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class BackupCreditLimitCompatTest {

    private val codec = BackupBundleCodec()

    @Test
    fun creditLimitRoundTripsAndOldBackupsStayReadable() {
        val withLimit = bundle(
            BackupClient(
                syncId = "c1",
                name = "Karim",
                createdAtEpochMillis = 1L,
                syncUpdatedAtEpochMillis = 1L,
                creditLimitCents = 250_000L,
            ),
        )
        val decoded = codec.decode(codec.encode(withLimit))
        assertEquals(250_000L, decoded.clients.single().creditLimitCents)

        val withoutLimit = bundle(
            BackupClient(
                syncId = "c2",
                name = "Old",
                createdAtEpochMillis = 1L,
                syncUpdatedAtEpochMillis = 1L,
            ),
        )
        val old = codec.decode(codec.encode(withoutLimit))
        assertNull(old.clients.single().creditLimitCents)
    }

    private fun bundle(client: BackupClient): BackupBundle = BackupBundle(
        manifest = BackupManifest(
            formatVersion = BackupBundle.CURRENT_FORMAT_VERSION,
            createdAtEpochMillis = 1L,
            appVersionName = "test",
            recordCounts = BackupRecordCounts(
                goals = 0,
                debtors = 0,
                debtPayments = 0,
                transfers = 0,
                expenses = 0,
                luckDiaryEntries = 0,
                clients = 1,
            ),
            contentSha256 = "",
        ),
        goals = emptyList(),
        debtors = emptyList(),
        debtPayments = emptyList(),
        transfers = emptyList(),
        expenses = emptyList(),
        luckDiaryEntries = emptyList(),
        clients = listOf(client),
        visionImage = null,
        preferences = BackupPreferences(
            appLanguage = "RU",
            currencyRegion = "TJS",
            welcomeSeen = true,
            voice = BackupVoicePreferences(false, 9, 0, "RU", "FEMALE", false),
            privacy = BackupPrivacyPreferences(false, false),
            gamification = BackupGamificationPreferences(0, null, emptySet(), null),
            autopilot = BackupAutopilotPreferences(false, 0L, "AVALANCHE", 19, 0, false),
            weeklyCheckIn = BackupWeeklyCheckInPreferences(false, 11),
            advisorHistoryJson = "[]",
            goalPsychology = BackupGoalPsychologyPreferences(
                psychotype = null,
                psychotypeAnswersJson = "[]",
                psychotypeTestCompleted = false,
                selectedFearIds = emptySet(),
                wordPowerEnabled = false,
                personalMotivation = "",
                paydayDayOfMonth = 1,
                payoffStrategy = "SNOWBALL",
                weeklyChecklistJson = "{}",
                activeChallengesJson = "[]",
                goalBadges = emptySet(),
            ),
            user = BackupUserPreferences(
                displayName = "",
                gender = "OTHER",
                age = 34,
                customFear = "",
                goalText = "",
                emotion = "CALM",
                priority = "SECURITY",
                onboardingCompleted = true,
            ),
            calendar = BackupCalendarPreferences(false, true, true, true, false),
            personalDebt = BackupPersonalDebtPreferences(
                debtNotificationsEnabled = true,
                debtAdvanceRemind1Day = true,
                debtAdvanceRemind3Days = true,
                debtAutoMessageEnabled = false,
                debtAutoMessageSms = true,
                debtAutoMessageWhatsapp = true,
                debtAutoMessageTelegram = false,
                debtAutoMessageEmail = true,
                debtDirectSmsEnabled = false,
            ),
        ),
    )
}
