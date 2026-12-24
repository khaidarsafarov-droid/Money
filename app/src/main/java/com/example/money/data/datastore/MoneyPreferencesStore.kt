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

private val Context.moneyPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "money_preferences",
)

class MoneyPreferencesStore(
    private val context: Context,
    private val syncQueueRecorder: SyncQueueRecorder? = null,
) : PortablePreferencesStorage {

    suspend fun clearAll() {
        context.moneyPreferencesDataStore.edit(MutablePreferences::clear)
    }

    val widgetSnapshot: Flow<WidgetGoalSnapshot> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            WidgetGoalSnapshot(
                currentAmount = prefs[MoneyPreferenceKeys.CURRENT_AMOUNT] ?: 0.0,
                targetAmount = prefs[MoneyPreferenceKeys.TARGET_AMOUNT] ?: 0.0,
                progressFraction = (prefs[MoneyPreferenceKeys.PROGRESS_FRACTION] ?: 0.0).toFloat(),
                progressPercent = prefs[MoneyPreferenceKeys.PROGRESS_PERCENT] ?: 0,
                remainingAmount = prefs[MoneyPreferenceKeys.REMAINING_AMOUNT] ?: 0.0,
                pendingCount = prefs[MoneyPreferenceKeys.PENDING_COUNT] ?: 0,
                updatedAt = prefs[MoneyPreferenceKeys.UPDATED_AT] ?: 0L,
                currencyRegion = CurrencyRegion.fromCode(
                    prefs[MoneyPreferenceKeys.CURRENCY_REGION] ?: CurrencyRegion.US.name,
                ),
                totalAccumulated = prefs[MoneyPreferenceKeys.TOTAL_ACCUMULATED] ?: 0.0,
                totalRemainingToGoal = prefs[MoneyPreferenceKeys.TOTAL_REMAINING_TO_GOAL] ?: 0.0,
                owedToMeCents = prefs[MoneyPreferenceKeys.OWED_TO_ME_CENTS] ?: 0L,
                owedToMeCount = prefs[MoneyPreferenceKeys.OWED_TO_ME_COUNT] ?: 0,
                iOweCents = prefs[MoneyPreferenceKeys.I_OWE_CENTS] ?: 0L,
                iOweCount = prefs[MoneyPreferenceKeys.I_OWE_COUNT] ?: 0,
                activeGoalsCount = prefs[MoneyPreferenceKeys.ACTIVE_GOALS_COUNT] ?: 0,
                overdueDebtCount = prefs[MoneyPreferenceKeys.OVERDUE_DEBT_COUNT] ?: 0,
                hideAmounts = prefs[MoneyPreferenceKeys.WIDGET_HIDE_AMOUNTS] ?: false,
                streakCount = prefs[MoneyPreferenceKeys.WIDGET_STREAK_COUNT] ?: 0,
                lastWinMessage = prefs[MoneyPreferenceKeys.WIDGET_LAST_WIN],
                scoreUsesDebts = prefs[MoneyPreferenceKeys.WIDGET_SCORE_USES_DEBTS] ?: false,
                featuredGoalName = prefs[MoneyPreferenceKeys.WIDGET_GOAL_NAME].orEmpty(),
                featuredGoalSavedCents = prefs[MoneyPreferenceKeys.WIDGET_GOAL_SAVED_CENTS] ?: 0L,
                featuredGoalTargetCents = prefs[MoneyPreferenceKeys.WIDGET_GOAL_TARGET_CENTS] ?: 0L,
                featuredGoalPercent = prefs[MoneyPreferenceKeys.WIDGET_GOAL_PERCENT] ?: 0,
                featuredGoalIsAction = prefs[MoneyPreferenceKeys.WIDGET_GOAL_IS_ACTION] ?: false,
            )
        }

    val businessDisplayName: Flow<String> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            prefs[MoneyPreferenceKeys.BUSINESS_DISPLAY_NAME].orEmpty()
        }.distinctUntilChanged()

    val usdToTjsRate: Flow<Double> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            prefs[MoneyPreferenceKeys.FX_USD_TO_TJS] ?: 10.80
        }.distinctUntilChanged()

    val rubToTjsRate: Flow<Double> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            prefs[MoneyPreferenceKeys.FX_RUB_TO_TJS] ?: 0.12
        }.distinctUntilChanged()

    suspend fun setBusinessDisplayName(name: String) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.BUSINESS_DISPLAY_NAME] = name.trim()
        }
    }

    suspend fun setOfflineFxRates(usdToTjs: Double, rubToTjs: Double) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.FX_USD_TO_TJS] = usdToTjs
            prefs[MoneyPreferenceKeys.FX_RUB_TO_TJS] = rubToTjs
        }
    }

    val currencyRegion: Flow<CurrencyRegion> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            CurrencyRegion.fromCode(
                prefs[MoneyPreferenceKeys.CURRENCY_REGION] ?: CurrencyRegion.US.name,
            )
        }.distinctUntilChanged()

    suspend fun writeWidgetSnapshot(snapshot: WidgetGoalSnapshot) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.CURRENT_AMOUNT] = snapshot.currentAmount
            prefs[MoneyPreferenceKeys.TARGET_AMOUNT] = snapshot.targetAmount
            prefs[MoneyPreferenceKeys.PROGRESS_FRACTION] = snapshot.progressFraction.toDouble()
            prefs[MoneyPreferenceKeys.PROGRESS_PERCENT] = snapshot.progressPercent
            prefs[MoneyPreferenceKeys.REMAINING_AMOUNT] = snapshot.remainingAmount
            prefs[MoneyPreferenceKeys.PENDING_COUNT] = snapshot.pendingCount
            prefs[MoneyPreferenceKeys.UPDATED_AT] = snapshot.updatedAt
            prefs[MoneyPreferenceKeys.CURRENCY_REGION] = snapshot.currencyRegion.name
            prefs.remove(MoneyPreferenceKeys.ACTIVE_ITEMS_JSON)
            prefs.remove(MoneyPreferenceKeys.GLOBAL_BALANCE)
            prefs.remove(MoneyPreferenceKeys.AVAILABLE_BALANCE)
            prefs.remove(MoneyPreferenceKeys.TOTAL_DEPOSITS)
            prefs.remove(MoneyPreferenceKeys.TOTAL_GOAL_ALLOCATED)
            prefs.remove(MoneyPreferenceKeys.TOTAL_EXPENSES)
            prefs[MoneyPreferenceKeys.TOTAL_ACCUMULATED] = snapshot.totalAccumulated
            prefs[MoneyPreferenceKeys.TOTAL_REMAINING_TO_GOAL] = snapshot.totalRemainingToGoal
            prefs[MoneyPreferenceKeys.OWED_TO_ME_CENTS] = snapshot.owedToMeCents
            prefs[MoneyPreferenceKeys.OWED_TO_ME_COUNT] = snapshot.owedToMeCount
            prefs[MoneyPreferenceKeys.I_OWE_CENTS] = snapshot.iOweCents
            prefs[MoneyPreferenceKeys.I_OWE_COUNT] = snapshot.iOweCount
            prefs[MoneyPreferenceKeys.ACTIVE_GOALS_COUNT] = snapshot.activeGoalsCount
            prefs[MoneyPreferenceKeys.OVERDUE_DEBT_COUNT] = snapshot.overdueDebtCount
            prefs[MoneyPreferenceKeys.WIDGET_HIDE_AMOUNTS] = snapshot.hideAmounts
            prefs[MoneyPreferenceKeys.WIDGET_SCORE_USES_DEBTS] = snapshot.scoreUsesDebts
            prefs[MoneyPreferenceKeys.WIDGET_STREAK_COUNT] = snapshot.streakCount
            if (snapshot.hasFeaturedGoal) {
                prefs[MoneyPreferenceKeys.WIDGET_GOAL_NAME] = snapshot.featuredGoalName
                prefs[MoneyPreferenceKeys.WIDGET_GOAL_SAVED_CENTS] = snapshot.featuredGoalSavedCents
                prefs[MoneyPreferenceKeys.WIDGET_GOAL_TARGET_CENTS] = snapshot.featuredGoalTargetCents
                prefs[MoneyPreferenceKeys.WIDGET_GOAL_PERCENT] = snapshot.featuredGoalPercent
                prefs[MoneyPreferenceKeys.WIDGET_GOAL_IS_ACTION] = snapshot.featuredGoalIsAction
            } else {
                prefs.remove(MoneyPreferenceKeys.WIDGET_GOAL_NAME)
                prefs.remove(MoneyPreferenceKeys.WIDGET_GOAL_SAVED_CENTS)
                prefs.remove(MoneyPreferenceKeys.WIDGET_GOAL_TARGET_CENTS)
                prefs.remove(MoneyPreferenceKeys.WIDGET_GOAL_PERCENT)
                prefs.remove(MoneyPreferenceKeys.WIDGET_GOAL_IS_ACTION)
            }
            snapshot.lastWinMessage?.let {
                prefs[MoneyPreferenceKeys.WIDGET_LAST_WIN] = it
            } ?: prefs.remove(MoneyPreferenceKeys.WIDGET_LAST_WIN)
        }
    }

    suspend fun setCurrencyRegion(region: CurrencyRegion) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.CURRENCY_REGION] = region.name
        }
    }

    override suspend fun exportPortable(): BackupPreferences =
        context.moneyPreferencesDataStore.data.first().toBackupPreferences(context)

    override suspend fun importPortable(preferences: BackupPreferences) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.applyBackupPreferences(context, preferences)
        }
    }

    val voiceReportSettings: Flow<VoiceReportSettings> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            prefs.toVoiceReportSettings()
        }

    suspend fun getVoiceSettingsSyncUpdatedAt(): Long? {
        val prefs = context.moneyPreferencesDataStore.data.first()
        return prefs[MoneyPreferenceKeys.VOICE_SETTINGS_SYNC_AT]
    }

    suspend fun applySyncedVoiceSettings(settings: SnapshotVoiceSettings) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writeVoiceReportSettings(
                VoiceReportSettings(
                    enabled = settings.enabled,
                    reportHour = settings.reportHour,
                    reportMinute = settings.reportMinute,
                    language = VoiceLanguage.fromStored(settings.language),
                    gender = VoiceGender.fromStored(settings.gender),
                    forceInSilentMode = settings.forceInSilentMode,
                    lastVoiceReportDate = settings.lastVoiceReportDate,
                    lastAppOpenDate = settings.lastAppOpenDate,
                ),
            )
            prefs[MoneyPreferenceKeys.VOICE_SETTINGS_SYNC_AT] = settings.syncUpdatedAt
        }
    }

    suspend fun updateVoiceReportSettings(transform: (VoiceReportSettings) -> VoiceReportSettings) {
        val syncUpdatedAt = System.currentTimeMillis()
        var updatedSettings: VoiceReportSettings? = null
        context.moneyPreferencesDataStore.edit { prefs ->
            val updated = transform(prefs.toVoiceReportSettings())
            prefs.writeVoiceReportSettings(updated)
            prefs[MoneyPreferenceKeys.VOICE_SETTINGS_SYNC_AT] = syncUpdatedAt
            updatedSettings = updated
        }
        updatedSettings?.let { settings ->
            syncQueueRecorder?.recordVoiceSettings(settings, syncUpdatedAt)
        }
    }

    suspend fun markVoiceReportDelivered(isoDate: String) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.LAST_VOICE_REPORT_DATE] = isoDate
        }
    }

    suspend fun markAppOpenedToday(isoDate: String) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.LAST_APP_OPEN_DATE] = isoDate
        }
    }

    val peerSyncEnabled: Flow<Boolean> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            prefs[MoneyPreferenceKeys.PEER_SYNC_ENABLED] == true
        }.distinctUntilChanged()

    suspend fun setPeerSyncEnabled(enabled: Boolean) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.PEER_SYNC_ENABLED] = enabled
        }
    }

    val appMode: Flow<AppMode> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            AppMode.fromStored(prefs[MoneyPreferenceKeys.APP_MODE])
        }

    suspend fun setAppMode(mode: AppMode) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.APP_MODE] = mode.name
        }
    }

    val privacySettings: Flow<PrivacySettings> =
        context.moneyPreferencesDataStore.data
            .map { prefs -> prefs.toPrivacySettings() }
            .distinctUntilChanged()

    suspend fun updatePrivacySettings(transform: (PrivacySettings) -> PrivacySettings) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writePrivacySettings(transform(prefs.toPrivacySettings()))
        }
    }

    val appearanceSettings: Flow<AppearanceSettings> =
        context.moneyPreferencesDataStore.data
            .map { prefs -> prefs.toAppearanceSettings() }
            .distinctUntilChanged()

    suspend fun updateAppearanceSettings(transform: (AppearanceSettings) -> AppearanceSettings) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writeAppearanceSettings(transform(prefs.toAppearanceSettings()))
        }
    }

    val autopilotSettings: Flow<AutopilotSettings> =
        context.moneyPreferencesDataStore.data.map { prefs -> prefs.toAutopilotSettings() }

    suspend fun updateAutopilotSettings(transform: (AutopilotSettings) -> AutopilotSettings) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writeAutopilotSettings(transform(prefs.toAutopilotSettings()))
        }
    }

    val gamificationState: Flow<GamificationState> =
        context.moneyPreferencesDataStore.data.map { prefs -> prefs.toGamificationState() }

    suspend fun updateGamificationState(transform: (GamificationState) -> GamificationState) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writeGamificationState(transform(prefs.toGamificationState()))
        }
    }

    val advisorHistoryJson: Flow<String> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            prefs[MoneyPreferenceKeys.ADVISOR_HISTORY_JSON] ?: "[]"
        }

    suspend fun writeAdvisorHistoryJson(json: String) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.ADVISOR_HISTORY_JSON] = json
        }
    }

    val weeklyCheckInSettings: Flow<WeeklyCheckInSettings> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            WeeklyCheckInSettings(
                enabled = prefs[MoneyPreferenceKeys.WEEKLY_CHECKIN_ENABLED] ?: false,
                hour = prefs[MoneyPreferenceKeys.WEEKLY_CHECKIN_HOUR] ?: 10,
            )
        }

    suspend fun updateWeeklyCheckInSettings(transform: (WeeklyCheckInSettings) -> WeeklyCheckInSettings) {
        context.moneyPreferencesDataStore.edit { prefs ->
            val updated = transform(
                WeeklyCheckInSettings(
                    enabled = prefs[MoneyPreferenceKeys.WEEKLY_CHECKIN_ENABLED] ?: false,
                    hour = prefs[MoneyPreferenceKeys.WEEKLY_CHECKIN_HOUR] ?: 10,
                ),
            )
            prefs[MoneyPreferenceKeys.WEEKLY_CHECKIN_ENABLED] = updated.enabled
            prefs[MoneyPreferenceKeys.WEEKLY_CHECKIN_HOUR] = updated.hour
        }
    }

    val goalPsychologyProfile: Flow<GoalPsychologyProfile> =
        context.moneyPreferencesDataStore.data.map { prefs -> prefs.toGoalPsychologyProfile() }

    suspend fun updateGoalPsychologyProfile(transform: (GoalPsychologyProfile) -> GoalPsychologyProfile) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writeGoalPsychologyProfile(transform(prefs.toGoalPsychologyProfile()))
        }
    }

    val userProfile: Flow<UserProfile> =
        context.moneyPreferencesDataStore.data.map { prefs -> prefs.toUserProfile() }

    /**
     * One payoff strategy. An explicit goal-screen value wins. If only the
     * autopilot value was stored, that choice is kept. If neither was stored,
     * both become the engine default (snowball).
     */
    val extraMonthlyCents: Flow<Long> =
        context.moneyPreferencesDataStore.data.map { prefs ->
            prefs[MoneyPreferenceKeys.EXTRA_MONTHLY_CENTS] ?: 0L
        }

    suspend fun setExtraMonthlyCents(cents: Long) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.EXTRA_MONTHLY_CENTS] = cents.coerceAtLeast(0L)
        }
    }

    suspend fun alignPayoffStrategy() {
        context.moneyPreferencesDataStore.edit { prefs ->
            val goal = prefs[MoneyPreferenceKeys.GOAL_PAYOFF_STRATEGY]
            val autopilot = prefs[MoneyPreferenceKeys.AUTOPILOT_STRATEGY]
            val chosen = when {
                goal != null -> AutopilotStrategy.fromStored(goal).name
                autopilot != null -> AutopilotStrategy.fromStored(autopilot).name
                else -> AutopilotStrategy.SNOWBALL.name
            }
            if (goal != chosen) prefs[MoneyPreferenceKeys.GOAL_PAYOFF_STRATEGY] = chosen
            if (autopilot != chosen) prefs[MoneyPreferenceKeys.AUTOPILOT_STRATEGY] = chosen
        }
    }

    suspend fun updateUserProfile(transform: (UserProfile) -> UserProfile) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writeUserProfile(transform(prefs.toUserProfile()))
        }
    }

    val calendarSettings: Flow<CalendarSettings> =
        context.moneyPreferencesDataStore.data.map { prefs -> prefs.toCalendarSettings() }

    suspend fun updateCalendarSettings(transform: (CalendarSettings) -> CalendarSettings) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writeCalendarSettings(transform(prefs.toCalendarSettings()))
        }
    }

    val notificationPermissionRequested: Flow<Boolean> =
        context.moneyPreferencesDataStore.data.map {
            it[MoneyPreferenceKeys.NOTIFICATION_PERMISSION_REQUESTED] ?: false
        }

    suspend fun setNotificationPermissionRequested(requested: Boolean) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs[MoneyPreferenceKeys.NOTIFICATION_PERMISSION_REQUESTED] = requested
        }
    }

    val personalBranchSettings: Flow<PersonalBranchSettings> =
        context.moneyPreferencesDataStore.data
            .map { prefs -> prefs.toPersonalBranchSettings() }
            .distinctUntilChanged()

    suspend fun updatePersonalBranchSettings(transform: (PersonalBranchSettings) -> PersonalBranchSettings) {
        context.moneyPreferencesDataStore.edit { prefs ->
            prefs.writePersonalBranchSettings(transform(prefs.toPersonalBranchSettings()))
        }
    }

    suspend fun wasPersonalDebtAutoMessageSentRecently(
        debtorId: Long,
        channel: com.example.money.messaging.MessagingChannel,
        withinMillis: Long,
    ): Boolean {
        val key = personalDebtAutoMessageDedupKey(debtorId, channel)
        val prefs = context.moneyPreferencesDataStore.data.first()
        val lastSent = prefs.toPersonalDebtAutoMessageDedupMap()[key] ?: return false
        return System.currentTimeMillis() - lastSent < withinMillis
    }

    suspend fun markPersonalDebtAutoMessageSent(
        debtorId: Long,
        channel: com.example.money.messaging.MessagingChannel,
    ) {
        val key = personalDebtAutoMessageDedupKey(debtorId, channel)
        context.moneyPreferencesDataStore.edit { prefs ->
            val map = prefs.toPersonalDebtAutoMessageDedupMap().toMutableMap()
            map[key] = System.currentTimeMillis()
            val cutoff = System.currentTimeMillis() - java.util.concurrent.TimeUnit.DAYS.toMillis(7)
            map.entries.removeIf { it.value < cutoff }
            prefs[MoneyPreferenceKeys.PERSONAL_DEBT_AUTO_MSG_DEDUP_JSON] = encodeLongMap(map)
        }
    }

    private fun personalDebtAutoMessageDedupKey(
        debtorId: Long,
        channel: com.example.money.messaging.MessagingChannel,
    ): String = "${debtorId}_${channel.name}"

}
