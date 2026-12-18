package com.example.money.ui.goal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.LuckDiaryEntry
import com.example.money.domain.repository.DebtorRepository
import com.example.money.domain.repository.LuckDiaryRepository
import com.example.money.domain.util.GoalChallengeEngines
import com.example.money.domain.util.GoalPsychologyEngines
import com.example.money.settings.AutopilotStrategy
import com.example.money.settings.GoalPsychologyProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class WeeklyChecklistUiState(
    val checkedDebts: Boolean = false,
    val madePayment: Boolean = false,
    val savedEmergency: Boolean = false,
    val pleasureOrRestraint: Boolean = false,
    val luckDiaryEntry: Boolean = false,
    val weekKey: String = "",
)

class GoalHubViewModel(
    private val debtorRepository: DebtorRepository,
    private val preferencesStore: MoneyPreferencesStore,
    private val luckDiaryRepository: LuckDiaryRepository,
) : ViewModel() {

    val profile: StateFlow<GoalPsychologyProfile> = preferencesStore.goalPsychologyProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalPsychologyProfile(),
    )

    private val _psychotypeTestPrompt = MutableStateFlow<Boolean?>(null)
    val psychotypeTestPrompt: StateFlow<Boolean?> = _psychotypeTestPrompt.asStateFlow()

    val debtors: StateFlow<List<Debtor>> = debtorRepository.getAllDebtors().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val luckEntries: StateFlow<List<LuckDiaryEntry>> = luckDiaryRepository.observeEntries().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val monthlyLuckSumCents: StateFlow<Long> = luckEntries
        .map { entries -> sumLuckCentsForMonth(entries, System.currentTimeMillis()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0L,
        )

    val payoffPlan: StateFlow<List<GoalPsychologyEngines.PayoffPlanItem>> = combine(
        debtors,
        profile,
    ) { list, prof ->
        val strategy = AutopilotStrategy.fromStored(prof.payoffStrategy)
        GoalPsychologyEngines.buildPayoffPlan(list, strategy)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val activeChallenges: StateFlow<List<GoalChallengeEngines.ActiveChallenge>> = combine(
        profile,
        debtors,
    ) { prof, list ->
        val parsed = GoalChallengeEngines.parseChallenges(prof.activeChallengesJson)
        GoalChallengeEngines.syncPaymentChallengeProgress(parsed, list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    init {
        viewModelScope.launch {
            val loaded = preferencesStore.goalPsychologyProfile.first()
            _psychotypeTestPrompt.value = !loaded.psychotypeTestCompleted
        }
        viewModelScope.launch {
            debtors
                .map { GoalChallengeEngines.computeGoalBadges(it) }
                .distinctUntilChanged()
                .collect { badges ->
                    val current = preferencesStore.goalPsychologyProfile.first().goalBadges
                    if (badges != current) {
                        preferencesStore.updateGoalPsychologyProfile { it.copy(goalBadges = badges) }
                    }
                }
        }
        viewModelScope.launch {
            debtors
                .map { list ->
                    val current = GoalChallengeEngines.parseChallenges(
                        preferencesStore.goalPsychologyProfile.first().activeChallengesJson,
                    )
                    GoalChallengeEngines.syncPaymentChallengeProgress(current, list)
                }
                .distinctUntilChanged()
                .collect { synced ->
                    val current = GoalChallengeEngines.parseChallenges(
                        preferencesStore.goalPsychologyProfile.first().activeChallengesJson,
                    )
                    if (synced != current) {
                        preferencesStore.updateGoalPsychologyProfile {
                            it.copy(activeChallengesJson = GoalChallengeEngines.encodeChallenges(synced))
                        }
                    }
                }
        }
    }

    fun submitPsychotypeTest(answers: List<Char>) {
        viewModelScope.launch {
            val type = GoalPsychologyEngines.determinePsychotype(answers)
            val json = JSONArray(answers.map { it.toString() }).toString()
            preferencesStore.updateGoalPsychologyProfile {
                it.copy(
                    psychotype = type,
                    psychotypeAnswersJson = json,
                    psychotypeTestCompleted = true,
                )
            }
            _psychotypeTestPrompt.value = false
        }
    }

    fun updateFears(fearIds: Set<String>) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { it.copy(selectedFearIds = fearIds) }
        }
    }

    fun updatePersonalMotivation(text: String) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { it.copy(personalMotivation = text) }
        }
    }

    fun setWordPowerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { it.copy(wordPowerEnabled = enabled) }
        }
    }

    fun setPayoffStrategy(strategy: AutopilotStrategy) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { it.copy(payoffStrategy = strategy.name) }
            preferencesStore.updateAutopilotSettings { it.copy(strategy = strategy) }
        }
    }

    fun importVisionPhoto(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val file = java.io.File(context.filesDir, "goal_vision_${System.currentTimeMillis()}.jpg")
            val saved = withContext(Dispatchers.IO) {
                copyVisionPhoto(
                    open = { context.contentResolver.openInputStream(uri) },
                    destination = file,
                )
            }
            if (saved) updateVisionPhotoPath(file.absolutePath)
        }
    }

    fun updateVisionPhotoPath(path: String?) {
        viewModelScope.launch {
            val previous = preferencesStore.goalPsychologyProfile.first().visionPhotoPath
            preferencesStore.updateGoalPsychologyProfile { it.copy(visionPhotoPath = path) }
            if (!previous.isNullOrBlank() && previous != path) {
                withContext(Dispatchers.IO) {
                    runCatching { java.io.File(previous).delete() }
                }
            }
        }
    }

    fun startChallenge(
        templateId: GoalChallengeEngines.ChallengeTemplateId,
        debtId: Long? = null,
        debtName: String? = null,
    ) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { currentProfile ->
                val current = GoalChallengeEngines.parseChallenges(currentProfile.activeChallengesJson)
                val challenge = GoalChallengeEngines.createChallenge(templateId, debtId, debtName)
                currentProfile.copy(
                    activeChallengesJson = GoalChallengeEngines.encodeChallenges(current + challenge),
                )
            }
        }
    }

    fun incrementChallengeDay(challengeId: String) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { currentProfile ->
                val current = GoalChallengeEngines.parseChallenges(currentProfile.activeChallengesJson)
                val updated = current.map { challenge ->
                    if (challenge.id != challengeId || challenge.completed) {
                        challenge
                    } else {
                        val next = challenge.progressDays + 1
                        val target = challenge.targetDays
                        challenge.copy(
                            progressDays = next,
                            completed = target != null && next >= target,
                        )
                    }
                }
                currentProfile.copy(
                    activeChallengesJson = GoalChallengeEngines.encodeChallenges(updated),
                )
            }
        }
    }

    fun removeChallenge(challengeId: String) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { currentProfile ->
                val current = GoalChallengeEngines.parseChallenges(currentProfile.activeChallengesJson)
                val updated = current.filterNot { it.id == challengeId }
                currentProfile.copy(
                    activeChallengesJson = GoalChallengeEngines.encodeChallenges(updated),
                )
            }
        }
    }

    fun deleteLuckEntry(entry: LuckDiaryEntry) {
        viewModelScope.launch {
            luckDiaryRepository.deleteEntry(entry)
        }
    }

    fun addLuckEntry(note: String, amountCents: Long?, category: String) {
        val trimmed = note.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            luckDiaryRepository.addEntry(
                LuckDiaryEntry(
                    entryDate = System.currentTimeMillis(),
                    note = trimmed,
                    amountCents = amountCents,
                    category = category,
                ),
            )
            updateChecklist { it.copy(luckDiaryEntry = true) }
        }
    }

    fun updateLuckEntry(entry: LuckDiaryEntry) {
        val trimmed = entry.note.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            luckDiaryRepository.updateEntry(entry.copy(note = trimmed))
        }
    }

    fun updateChecklist(transform: (WeeklyChecklistUiState) -> WeeklyChecklistUiState) {
        viewModelScope.launch {
            preferencesStore.updateGoalPsychologyProfile { currentProfile ->
                val current = decodeChecklist(currentProfile.weeklyChecklistJson)
                val updated = transform(current)
                currentProfile.copy(weeklyChecklistJson = encodeChecklist(updated))
            }
        }
    }

    private fun decodeChecklist(
        json: String,
        now: Long = System.currentTimeMillis(),
    ): WeeklyChecklistUiState {
        val currentWeek = currentIsoWeekKey(now)
        if (json.isBlank() || json == "{}") {
            return WeeklyChecklistUiState(weekKey = currentWeek)
        }
        return try {
            val obj = JSONObject(json)
            val weekKey = obj.optString("weekKey", "")
            if (weekKey != currentWeek) {
                WeeklyChecklistUiState(weekKey = currentWeek)
            } else {
                WeeklyChecklistUiState(
                    checkedDebts = obj.optBoolean("checkedDebts"),
                    madePayment = obj.optBoolean("madePayment"),
                    savedEmergency = obj.optBoolean("savedEmergency"),
                    pleasureOrRestraint = obj.optBoolean("pleasureOrRestraint"),
                    luckDiaryEntry = obj.optBoolean("luckDiaryEntry"),
                    weekKey = weekKey,
                )
            }
        } catch (_: Exception) {
            WeeklyChecklistUiState(weekKey = currentWeek)
        }
    }

    private fun encodeChecklist(state: WeeklyChecklistUiState): String =
        JSONObject()
            .put("checkedDebts", state.checkedDebts)
            .put("madePayment", state.madePayment)
            .put("savedEmergency", state.savedEmergency)
            .put("pleasureOrRestraint", state.pleasureOrRestraint)
            .put("luckDiaryEntry", state.luckDiaryEntry)
            .put("weekKey", state.weekKey.ifBlank { currentIsoWeekKey() })
            .toString()

    companion object {
        fun currentIsoWeekKey(
            now: Long = System.currentTimeMillis(),
            zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
        ): String {
            val date = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            val weekYear = date.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
            val week = date.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            return "$weekYear-W$week"
        }

        fun decodeChecklistForUi(
            json: String,
            now: Long = System.currentTimeMillis(),
        ): WeeklyChecklistUiState {
            val currentWeek = currentIsoWeekKey(now)
            if (json.isBlank() || json == "{}") {
                return WeeklyChecklistUiState(weekKey = currentWeek)
            }
            return try {
                val obj = JSONObject(json)
                val weekKey = obj.optString("weekKey", "")
                if (weekKey != currentWeek) {
                    WeeklyChecklistUiState(weekKey = currentWeek)
                } else {
                    WeeklyChecklistUiState(
                        checkedDebts = obj.optBoolean("checkedDebts"),
                        madePayment = obj.optBoolean("madePayment"),
                        savedEmergency = obj.optBoolean("savedEmergency"),
                        pleasureOrRestraint = obj.optBoolean("pleasureOrRestraint"),
                        luckDiaryEntry = obj.optBoolean("luckDiaryEntry"),
                        weekKey = weekKey,
                    )
                }
            } catch (_: Exception) {
                WeeklyChecklistUiState(weekKey = currentWeek)
            }
        }
    }

    private suspend fun syncChallengeProgressFromPayments(debtors: List<Debtor>) {
        val current = GoalChallengeEngines.parseChallenges(profile.value.activeChallengesJson)
        val synced = GoalChallengeEngines.syncPaymentChallengeProgress(current, debtors)
        if (synced != current) {
            preferencesStore.updateGoalPsychologyProfile {
                it.copy(activeChallengesJson = GoalChallengeEngines.encodeChallenges(synced))
            }
        }
    }

    class Factory(
        private val debtorRepository: DebtorRepository,
        private val preferencesStore: MoneyPreferencesStore,
        private val luckDiaryRepository: LuckDiaryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GoalHubViewModel::class.java)) {
                return GoalHubViewModel(debtorRepository, preferencesStore, luckDiaryRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

internal fun sumLuckCentsForMonth(entries: List<LuckDiaryEntry>, now: Long): Long {
    val calendar = java.util.Calendar.getInstance().apply { timeInMillis = now }
    val month = calendar.get(java.util.Calendar.MONTH)
    val year = calendar.get(java.util.Calendar.YEAR)
    return entries
        .filter { entry ->
            val entryCalendar = java.util.Calendar.getInstance().apply { timeInMillis = entry.entryDate }
            entryCalendar.get(java.util.Calendar.MONTH) == month &&
                entryCalendar.get(java.util.Calendar.YEAR) == year
        }
        .sumOf { it.amountCents ?: 0L }
}

internal fun copyVisionPhoto(open: () -> java.io.InputStream?, destination: java.io.File): Boolean {
    return try {
        val input = open() ?: return false
        input.use { stream ->
            destination.outputStream().use { output -> stream.copyTo(output) }
        }
        if (!destination.exists() || destination.length() == 0L) {
            destination.delete()
            false
        } else {
            true
        }
    } catch (_: Exception) {
        destination.delete()
        false
    }
}
