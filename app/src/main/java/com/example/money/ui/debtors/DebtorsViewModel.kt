package com.example.money.ui.debtors

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.LoanCategory
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.OverpaymentResult
import com.example.money.domain.util.ClientIdentity
import com.example.money.domain.util.ImportedDebt
import com.example.money.settings.AppMode
import com.example.money.domain.model.DashboardDebtMetrics
import com.example.money.domain.model.DebtStatus
import com.example.money.domain.repository.DebtorRepository
import com.example.money.domain.util.DebtAutopilotEngine
import com.example.money.domain.util.DebtMetricsEngine
import com.example.money.domain.util.MoneyMath
import com.example.money.calendar.DebtCalendarSyncService
import com.example.money.notification.DebtReminderCoordinator
import com.example.money.notification.DebtReminderScheduler
import com.example.money.notification.PersonalDebtMessageScheduler
import com.example.money.settings.AutopilotSettings
import com.example.money.settings.AutopilotStrategy
import com.example.money.settings.CalendarSettings
import com.example.money.settings.PersonalBranchSettings
import com.example.money.settings.PrivacySettings
import com.example.money.settings.UserProfile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class AdvisorChatMessage(
    val role: AdvisorRole,
    val text: String,
)

enum class AdvisorRole {
    USER,
    ADVISOR,
}

class DebtorsViewModel(
    private val debtorRepository: DebtorRepository,
    private val debtReminderScheduler: DebtReminderScheduler,
    private val preferencesStore: MoneyPreferencesStore,
    private val debtCalendarSyncService: DebtCalendarSyncService,
    private val personalDebtMessageScheduler: PersonalDebtMessageScheduler? = null,
    private val premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
    private val clientRepository: com.example.money.domain.repository.ClientRepository? = null,
) : ViewModel() {

    private val _accessEvents = MutableStateFlow<com.example.money.domain.premium.AccessDecision?>(null)
    val accessDecision: StateFlow<com.example.money.domain.premium.AccessDecision?> = _accessEvents.asStateFlow()

    fun consumeAccessDecision() {
        _accessEvents.value = null
    }

    private val _creditLimitWarning = MutableStateFlow<String?>(null)
    val creditLimitWarning: StateFlow<String?> = _creditLimitWarning.asStateFlow()

    fun dismissCreditLimitWarning() {
        _creditLimitWarning.value = null
    }

    private val _advisorMessages = MutableStateFlow<List<AdvisorChatMessage>>(emptyList())
    val advisorMessages: StateFlow<List<AdvisorChatMessage>> = _advisorMessages.asStateFlow()

    private val _celebrationDebtor = MutableStateFlow<Debtor?>(null)
    val celebrationDebtor: StateFlow<Debtor?> = _celebrationDebtor.asStateFlow()

    private val _pendingCalendarClose = MutableStateFlow<Debtor?>(null)
    val pendingCalendarClose: StateFlow<Debtor?> = _pendingCalendarClose.asStateFlow()

    private val _calendarMessage = MutableStateFlow<String?>(null)
    val calendarMessage: StateFlow<String?> = _calendarMessage.asStateFlow()
    private var calendarMessageNonce = 0

    fun dismissCalendarMessage() {
        _calendarMessage.value = null
    }

    private fun postCalendarMessage(key: String) {
        calendarMessageNonce += 1
        _calendarMessage.value = "$key#$calendarMessageNonce"
    }

    fun dismissCalendarClosePrompt() {
        _pendingCalendarClose.value = null
    }

    fun confirmRemoveCalendarEvent(remove: Boolean) {
        val debtor = _pendingCalendarClose.value ?: return
        _pendingCalendarClose.value = null
        viewModelScope.launch {
            if (remove) {
                debtCalendarSyncService.deleteDebtEvent(debtor.calendarEventId, debtor.id)
                persistCalendarState(debtor, eventId = null, failed = false)
            } else {
                val paid = debtorRepository.getDebtorById(debtor.id) ?: debtor
                syncDebtToCalendar(paid, markClosed = true)
            }
        }
    }

    fun dismissCelebration() {
        _celebrationDebtor.value = null
    }

    fun dismissCheckIn() {
        _showCheckIn.value = false
    }

    private val _showCheckIn = MutableStateFlow(false)
    val showCheckIn: StateFlow<Boolean> = _showCheckIn.asStateFlow()

    fun openCheckIn() {
        _showCheckIn.value = true
    }

    val weeklyCheckInSettings: StateFlow<com.example.money.settings.WeeklyCheckInSettings> =
        preferencesStore.weeklyCheckInSettings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = com.example.money.settings.WeeklyCheckInSettings(),
        )

    suspend fun updateWeeklyCheckInSettings(
        transform: (com.example.money.settings.WeeklyCheckInSettings) -> com.example.money.settings.WeeklyCheckInSettings,
    ) {
        preferencesStore.updateWeeklyCheckInSettings(transform)
    }

    private val _debtorsLoadFailed = MutableStateFlow(false)
    val debtorsLoadFailed: StateFlow<Boolean> = _debtorsLoadFailed.asStateFlow()

    private val allDebtors = debtorRepository.getAllDebtors()
        .retryWhen { cause, attempt ->
            if (cause is CancellationException) false else attempt < 3
        }
        .onEach { _debtorsLoadFailed.value = false }
        .catch { exception ->
            if (exception is CancellationException) throw exception
            Log.e(TAG, "Failed to load debtors", exception)
            _debtorsLoadFailed.value = true
        }

    val allDebtorsList: StateFlow<List<Debtor>> = allDebtors.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val privacySettings: StateFlow<PrivacySettings> = preferencesStore.privacySettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PrivacySettings(),
    )

    val autopilotSettings: StateFlow<AutopilotSettings> = preferencesStore.autopilotSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AutopilotSettings(),
    )

    val calendarSettings: StateFlow<CalendarSettings> = preferencesStore.calendarSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarSettings(),
    )

    val personalBranchSettings: StateFlow<PersonalBranchSettings> =
        preferencesStore.personalBranchSettings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PersonalBranchSettings(),
        )

    init {
        viewModelScope.launch {
            var reminderSignatures = emptyMap<Long, DebtReminderCoordinator.ReminderSignature>()
            combine(
                preferencesStore.personalBranchSettings,
                allDebtors,
            ) { settings, debtors ->
                settings to debtors
            }.collect { (settings, debtors) ->
                reminderSignatures = DebtReminderCoordinator.syncAdvanceReminders(
                    scheduler = debtReminderScheduler,
                    settings = settings,
                    previous = reminderSignatures,
                    debtors = debtors,
                )
            }
        }
    }

    suspend fun getDebtorById(id: Long): Debtor? = debtorRepository.getDebtorById(id)

    fun updatePersonalBranchSettings(transform: (PersonalBranchSettings) -> PersonalBranchSettings) {
        viewModelScope.launch {
            preferencesStore.updatePersonalBranchSettings(transform)
            val settings = preferencesStore.personalBranchSettings.first()
            personalDebtMessageScheduler?.syncSchedule(settings)
        }
    }

    val debtMetrics: StateFlow<DashboardDebtMetrics> = allDebtors
        .mapMetrics()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardDebtMetrics(0, 0, 0, 0),
        )

    init {
        viewModelScope.launch {
            val json = preferencesStore.advisorHistoryJson.first()
            _advisorMessages.value = decodeAdvisorMessages(json)
        }
    }

    fun askAdvisor(
        promptId: String,
        rawText: String = "",
        totalAccumulatedCents: Long = 0L,
        remainingToGoalCents: Long = 0L,
    ) {
        // Advisor UI is removed; keep the method so leftover call sites compile.
    }

    fun askAdvisorFreeText(
        text: String,
        totalAccumulatedCents: Long = 0L,
        remainingToGoalCents: Long = 0L,
    ) {
        askAdvisor(
            promptId = "",
            rawText = text,
            totalAccumulatedCents = totalAccumulatedCents,
            remainingToGoalCents = remainingToGoalCents,
        )
    }

    fun clearAdvisorHistory() {
        viewModelScope.launch {
            _advisorMessages.value = emptyList()
            preferencesStore.writeAdvisorHistoryJson("[]")
        }
    }

    fun addDebtor(
        name: String,
        amountCents: Long,
        dateGiven: Long,
        dateDue: Long,
        debtType: DebtType,
        affectsBalance: Boolean,
        note: String = "",
        currency: String = com.example.money.domain.util.Formatters.activeRegion.currencyCode,
        loanCategory: LoanCategory = LoanCategory.OTHER,
        interestRateBps: Int = 0,
        contactLookupKey: String? = null,
        contactUri: String? = null,
        contactPhotoUri: String? = null,
        phone: String = "",
        email: String = "",
    ) {
        viewModelScope.launch {
            saveDebt(
                name = name,
                amountCents = amountCents,
                dateGiven = dateGiven,
                dateDue = dateDue,
                debtType = debtType,
                affectsBalance = affectsBalance,
                note = note,
                currency = currency,
                loanCategory = loanCategory,
                interestRateBps = interestRateBps,
                contactLookupKey = contactLookupKey,
                contactUri = contactUri,
                contactPhotoUri = contactPhotoUri,
                phone = phone,
                email = email,
            )
        }
    }

    /** Work mode only. Matching names or phones become a history entry on the existing debtor. */
    suspend fun importDebts(rows: List<ImportedDebt>, currency: String, debtType: DebtType): Int {
        if (preferencesStore.appMode.first() != AppMode.PROFESSIONAL) return 0
        val gate = premiumFeatureGate
        if (gate != null) {
            val decision = gate.canBulkImport(AppMode.PROFESSIONAL)
            if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                _accessEvents.value = decision
                return 0
            }
        }
        val givenAt = System.currentTimeMillis()
        var saved = 0
        for (row in rows) {
            val ok = saveDebt(
                name = row.name,
                amountCents = row.amountCents,
                dateGiven = givenAt,
                dateDue = row.dateDue,
                debtType = debtType,
                affectsBalance = false,
                currency = currency,
                phone = row.phone,
            )
            if (ok) saved += 1
        }
        return saved
    }

    private suspend fun saveDebt(
        name: String,
        amountCents: Long,
        dateGiven: Long,
        dateDue: Long,
        debtType: DebtType,
        affectsBalance: Boolean,
        note: String = "",
        currency: String = com.example.money.domain.util.Formatters.activeRegion.currencyCode,
        loanCategory: LoanCategory = LoanCategory.OTHER,
        interestRateBps: Int = 0,
        contactLookupKey: String? = null,
        contactUri: String? = null,
        contactPhotoUri: String? = null,
        phone: String = "",
        email: String = "",
    ): Boolean {
        if (amountCents <= 0L || name.isBlank()) return false
        val mode = preferencesStore.appMode.first()
        if (mode == AppMode.PROFESSIONAL) {
            val match = ClientIdentity.findMatch(
                debtorRepository.getAllDebtors().first(),
                name,
                phone,
                debtType,
            )
            if (match != null) {
                maybeWarnCreditLimit(name, match.remainingAmountCents + amountCents)
                return mergeDebt(match, amountCents, dateGiven, dateDue, note, phone)
            }
            val gate = premiumFeatureGate
            if (gate != null) {
                val activeCount = debtorRepository.getActiveDebtors().first().size
                val decision = gate.canCreateBusinessDebt(
                    appMode = mode,
                    isNewDistinctDebt = true,
                    activeBusinessDebtCount = activeCount,
                )
                if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                    _accessEvents.value = decision
                    return false
                }
            }
            maybeWarnCreditLimit(name, amountCents)
        }
        return try {
            val id = debtorRepository.addDebtor(
                Debtor(
                    name = name.trim(),
                    targetAmountCents = amountCents,
                    currency = currency,
                    debtType = debtType,
                    affectsBalance = affectsBalance,
                    note = note,
                    dateGiven = dateGiven,
                    dateDue = dateDue,
                    loanCategory = loanCategory,
                    interestRateBps = interestRateBps,
                    contactLookupKey = contactLookupKey,
                    contactUri = contactUri,
                    contactPhotoUri = contactPhotoUri,
                    phone = phone.trim(),
                    email = email.trim(),
                ),
            )
            val created = debtorRepository.getDebtorById(id)
            if (created != null && !created.isPaid) {
                scheduleDebtReminders(created)
                syncDebtToCalendar(created)
            }
            created != null
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to add debtor", exception)
            false
        }
    }

    private suspend fun mergeDebt(
        match: Debtor,
        amountCents: Long,
        givenAt: Long,
        dateDue: Long,
        note: String,
        phone: String,
    ): Boolean {
        return addDebtAdvanceSync(match.id, amountCents, givenAt, note, dateDue, phone)
    }

    fun updateDebtor(
        debtor: Debtor,
        name: String,
        amountCents: Long,
        dateGiven: Long,
        dateDue: Long,
        affectsBalance: Boolean,
        note: String = "",
        loanCategory: LoanCategory = debtor.loanCategory,
        interestRateBps: Int = debtor.interestRateBps,
        contactLookupKey: String? = debtor.contactLookupKey,
        contactUri: String? = debtor.contactUri,
        contactPhotoUri: String? = debtor.contactPhotoUri,
        phone: String = debtor.phone,
        email: String = debtor.email,
        currency: String = debtor.currency,
    ) {
        viewModelScope.launch {
            val targetCents = amountCents
            val previousAffectsBalance = debtor.affectsBalance
            val updated = debtor.copy(
                name = name,
                targetAmountCents = targetCents,
                dateGiven = dateGiven,
                dateDue = dateDue,
                affectsBalance = affectsBalance,
                note = note,
                loanCategory = loanCategory,
                interestRateBps = interestRateBps,
                contactLookupKey = contactLookupKey,
                contactUri = contactUri,
                contactPhotoUri = contactPhotoUri,
                phone = phone.trim(),
                email = email.trim(),
                currency = currency.ifBlank { debtor.currency },
            )
            debtorRepository.updateDebtor(updated, previousAffectsBalance)
            val latest = debtorRepository.getDebtorById(debtor.id) ?: return@launch
            if (latest.isPaid) {
                debtReminderScheduler.cancel(latest.id)
            } else {
                debtReminderScheduler.cancel(latest.id)
                scheduleDebtReminders(latest)
                syncDebtToCalendar(latest)
            }
        }
    }

    private suspend fun scheduleDebtReminders(debtor: Debtor) {
        val settings = preferencesStore.personalBranchSettings.first()
        if (!settings.notificationsEnabledFor(debtor.mode)) {
            debtReminderScheduler.cancel(debtor.id)
            return
        }
        debtReminderScheduler.schedule(
            debtor,
            reminderHour = settings.reminderHour,
            reminderMinute = settings.reminderMinute,
            preserveSnooze = false,
        )
        debtReminderScheduler.scheduleAdvanceReminders(debtor, settings)
    }

    suspend fun addDebtAdvanceSync(
        debtorId: Long,
        amountCents: Long,
        givenAt: Long,
        note: String,
        dateDue: Long? = null,
        phone: String? = null,
    ): Boolean {
        val saved = debtorRepository.addDebtAdvance(debtorId, amountCents, givenAt, note, dateDue, phone)
        val debtor = debtorRepository.getDebtorById(debtorId)
        if (saved && debtor != null && !debtor.isPaid) {
            scheduleDebtReminders(debtor)
            syncDebtToCalendar(debtor, force = true)
            if (debtor.mode == AppMode.PROFESSIONAL) {
                maybeWarnCreditLimit(debtor.name, debtor.remainingAmountCents)
            }
        }
        return saved
    }

    private suspend fun maybeWarnCreditLimit(clientName: String, projectedDebtCents: Long) {
        val gate = premiumFeatureGate ?: return
        if (!gate.isPremium()) return
        val repo = clientRepository ?: return
        val client = repo.observeClients(clientName).first()
            .firstOrNull { it.name.equals(clientName, ignoreCase = true) }
            ?: return
        val limit = client.creditLimitCents ?: return
        if (projectedDebtCents > limit) {
            _creditLimitWarning.value = clientName
        }
    }

    suspend fun resolveOverpaymentSync(
        debtorId: Long,
        enteredCents: Long,
        openCounter: Boolean,
    ): OverpaymentResult {
        val result = debtorRepository.resolveOverpayment(debtorId, enteredCents, openCounter)
        if (result is OverpaymentResult.Rejected) return result
        debtReminderScheduler.cancel(debtorId)
        debtorRepository.getDebtorById(debtorId)?.let { settled ->
            if (settled.isPaid) {
                syncDebtToCalendar(settled, markClosed = true, force = true)
                _celebrationDebtor.value = settled
                if (!settled.calendarEventId.isNullOrBlank()) {
                    _pendingCalendarClose.value = settled
                }
            }
        }
        if (result is OverpaymentResult.CounterOpened) {
            debtorRepository.getDebtorById(result.debtId)?.let { created ->
                scheduleDebtReminders(created)
                syncDebtToCalendar(created, force = true)
            }
        }
        return result
    }

    suspend fun settleExactSync(debtorId: Long): Boolean {
        val debtor = debtorRepository.getDebtorById(debtorId) ?: return false
        val remaining = debtor.remainingAmountCents
        if (remaining <= 0L) return false
        return processPaymentSync(debtorId, remaining, false)
    }

    suspend fun openCounterDebtSync(debtorId: Long, extraCents: Long): Boolean {
        val createdId = debtorRepository.openCounterDebt(debtorId, extraCents) ?: return false
        debtReminderScheduler.cancel(debtorId)
        debtorRepository.getDebtorById(debtorId)?.let { settled ->
            if (settled.isPaid) {
                syncDebtToCalendar(settled, markClosed = true, force = true)
            }
        }
        debtorRepository.getDebtorById(createdId)?.let { created ->
            scheduleDebtReminders(created)
            syncDebtToCalendar(created, force = true)
        }
        return true
    }

    suspend fun processPaymentSync(
        debtorId: Long,
        amountCents: Long,
        affectsBalance: Boolean,
        paidAt: Long = System.currentTimeMillis(),
    ): Boolean = recordPaymentSync(debtorId, amountCents, affectsBalance, paidAt) != null

    suspend fun recordPaymentSync(
        debtorId: Long,
        amountCents: Long,
        affectsBalance: Boolean,
        paidAt: Long = System.currentTimeMillis(),
    ): Long? {
        val paymentId = debtorRepository.recordDebtPayment(debtorId, amountCents, affectsBalance, paidAt)
        val debtor = debtorRepository.getDebtorById(debtorId)
        if (debtor?.isPaid == true) {
            debtReminderScheduler.cancel(debtorId)
            _celebrationDebtor.value = debtor
            if (!debtor.calendarEventId.isNullOrBlank()) {
                _pendingCalendarClose.value = debtor
            }
        }
        if (paymentId != null && debtor != null && !debtor.isPaid) {
            syncDebtToCalendar(debtor, force = true)
        }
        return paymentId
    }

    suspend fun undoPaymentSync(debtorId: Long, paymentId: Long) {
        debtorRepository.undoDebtPayment(debtorId, paymentId)
        if (_pendingCalendarClose.value?.id == debtorId) {
            _pendingCalendarClose.value = null
        }
        val debtor = debtorRepository.getDebtorById(debtorId) ?: return
        if (debtor.isPaid) {
            debtReminderScheduler.cancel(debtorId)
        } else {
            scheduleDebtReminders(debtor)
            if (_celebrationDebtor.value?.id == debtorId) {
                _celebrationDebtor.value = null
            }
        }
    }

    suspend fun updatePaymentSync(
        debtorId: Long,
        paymentId: Long,
        amountCents: Long,
        paidAt: Long,
    ): Boolean {
        val ok = debtorRepository.updateDebtPayment(debtorId, paymentId, amountCents, paidAt)
        if (ok) refreshDebtorAfterLedgerChange(debtorId)
        return ok
    }

    suspend fun restorePaymentSync(
        debtorId: Long,
        amountCents: Long,
        paidAt: Long,
        affectsBalance: Boolean,
    ): Long? = recordPaymentSync(debtorId, amountCents, affectsBalance, paidAt)

    suspend fun updateAdvanceSync(
        debtorId: Long,
        advanceId: Long,
        amountCents: Long,
        givenAt: Long,
        note: String,
    ): Boolean {
        val ok = debtorRepository.updateDebtAdvance(debtorId, advanceId, amountCents, givenAt, note)
        if (ok) refreshDebtorAfterLedgerChange(debtorId)
        return ok
    }

    suspend fun deleteAdvanceSync(debtorId: Long, advanceId: Long): Boolean {
        val ok = debtorRepository.deleteDebtAdvance(debtorId, advanceId)
        if (ok) refreshDebtorAfterLedgerChange(debtorId)
        return ok
    }

    suspend fun restoreAdvanceSync(
        debtorId: Long,
        amountCents: Long,
        givenAt: Long,
        note: String,
    ): Boolean = addDebtAdvanceSync(debtorId, amountCents, givenAt, note)

    private suspend fun refreshDebtorAfterLedgerChange(debtorId: Long) {
        val debtor = debtorRepository.getDebtorById(debtorId) ?: return
        if (debtor.isPaid) {
            debtReminderScheduler.cancel(debtorId)
            if (!debtor.calendarEventId.isNullOrBlank()) {
                _pendingCalendarClose.value = debtor
            }
        } else {
            scheduleDebtReminders(debtor)
            if (_celebrationDebtor.value?.id == debtorId) {
                _celebrationDebtor.value = null
            }
            syncDebtToCalendar(debtor, force = true)
        }
    }

    suspend fun markAsPaidReturningId(id: Long): Long? {
        val debtor = debtorRepository.getDebtorById(id) ?: return null
        if (debtor.isPaid) return null
        val remaining = debtor.remainingAmountCents
        val affectsBalance = debtor.debtType == DebtType.CREDITOR
        if (remaining <= 0L) {
            debtorRepository.markAsPaid(id, affectsBalance)
            return null
        }
        return recordPaymentSync(id, remaining, affectsBalance)
    }

    fun stageDelete(debtor: Debtor) {
        debtorRepository.stageDelete(debtor)
    }

    fun unstageDelete(id: Long) {
        debtorRepository.unstageDelete(id)
    }

    fun hasStagedDeletes(): Boolean = debtorRepository.hasStagedDeletes()

    fun commitDelete(debtor: Debtor) {
        deleteDebtor(debtor)
    }

    fun commitStagedDeletes() {
        debtorRepository.stagedDebtors().forEach(::deleteDebtor)
    }

    suspend fun applyMicroPaymentSync(): DebtAutopilotEngine.MicroPaymentPlan? = null

    fun markAsPaid(id: Long) {
        viewModelScope.launch {
            val debtor = debtorRepository.getDebtorById(id) ?: return@launch
            val affectsBalance = debtor.debtType == DebtType.CREDITOR
            debtorRepository.markAsPaid(id, affectsBalance)
            debtReminderScheduler.cancel(id)
            val closed = debtorRepository.getDebtorById(id) ?: debtor.copy(status = DebtStatus.COMPLETED)
            syncDebtToCalendar(closed, markClosed = true, force = true)
            if (!closed.calendarEventId.isNullOrBlank()) {
                _pendingCalendarClose.value = closed
            }
            _celebrationDebtor.value = closed
        }
    }

    fun deleteDebtor(debtor: Debtor) {
        viewModelScope.launch {
            purgeDebtor(debtor)
        }
    }

    private suspend fun purgeDebtor(debtor: Debtor) {
        debtCalendarSyncService.deleteDebtEvent(debtor.calendarEventId, debtor.id)
        debtorRepository.deleteDebtor(debtor)
        debtorRepository.unstageDelete(debtor.id)
        debtReminderScheduler.cancel(debtor.id)
    }

    fun syncDebtToCalendarManually(debtor: Debtor) {
        viewModelScope.launch {
            syncDebtToCalendar(debtor, force = true)
        }
    }

    fun removeDebtFromCalendarManually(debtor: Debtor) {
        viewModelScope.launch {
            val removed = debtCalendarSyncService.deleteDebtEvent(debtor.calendarEventId, debtor.id)
            persistCalendarState(debtor, eventId = null, failed = !removed)
            postCalendarMessage(if (removed) "calendar_removed" else "calendar_failed")
        }
    }

    suspend fun updateCalendarSettings(transform: (CalendarSettings) -> CalendarSettings) {
        preferencesStore.updateCalendarSettings(transform)
    }

    private suspend fun syncDebtToCalendar(
        debtor: Debtor,
        markClosed: Boolean = false,
        force: Boolean = false,
    ) {
        val settings = preferencesStore.calendarSettings.first()
        if (!force && !settings.autoSyncEnabled) return
        val profile = preferencesStore.userProfile.first()
        val result = debtCalendarSyncService.upsertDebtEvent(
            debtor = debtor,
            settings = settings,
            displayName = profile.resolvedDisplayName(debtCalendarSyncService.defaultDisplayName()),
            markClosed = markClosed,
            force = force,
        )
        persistCalendarState(debtor, result.eventId, result.failed)
        if (result.failed) {
            postCalendarMessage("calendar_failed")
        }
    }

    private suspend fun persistCalendarState(debtor: Debtor, eventId: String?, failed: Boolean) {
        val latest = debtorRepository.getDebtorById(debtor.id) ?: return
        debtorRepository.updateDebtor(
            latest.copy(
                calendarEventId = eventId,
                calendarSyncFailed = failed,
            ),
            latest.affectsBalance,
        )
    }

    fun retryCalendarSyncIfNeeded() {
        viewModelScope.launch {
            retryFailedCalendarSyncs()
        }
    }


    private suspend fun retryFailedCalendarSyncs() {
        val settings = preferencesStore.calendarSettings.first()
        if (!settings.autoSyncEnabled || !debtCalendarSyncService.hasPermissions()) return
        allDebtorsList.value
            .filter { !it.isPaid && (it.calendarSyncFailed || it.calendarEventId.isNullOrBlank()) }
            .forEach { syncDebtToCalendar(it) }
    }

    init {
        viewModelScope.launch {
            retryFailedCalendarSyncs()
        }
    }

    fun scheduleReminder(debtor: Debtor): Boolean =
        debtReminderScheduler.showNow(debtor)

    private companion object {
        const val TAG = "DebtorsViewModel"

        private fun kotlinx.coroutines.flow.Flow<List<Debtor>>.mapMetrics() =
            map { DebtMetricsEngine.computeMetrics(it) }

        private fun encodeAdvisorMessages(messages: List<AdvisorChatMessage>): String {
            val array = JSONArray()
            messages.forEach { message ->
                array.put(
                    JSONObject()
                        .put("role", message.role.name)
                        .put("text", message.text),
                )
            }
            return array.toString()
        }

        private fun decodeAdvisorMessages(raw: String): List<AdvisorChatMessage> {
            if (raw.isBlank()) return emptyList()
            return try {
                val array = JSONArray(raw)
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.getJSONObject(index)
                        add(
                            AdvisorChatMessage(
                                role = AdvisorRole.valueOf(item.getString("role")),
                                text = item.getString("text"),
                            ),
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    class Factory(
        private val debtorRepository: DebtorRepository,
        private val debtReminderScheduler: DebtReminderScheduler,
        private val preferencesStore: MoneyPreferencesStore,
        private val debtCalendarSyncService: DebtCalendarSyncService,
        private val personalDebtMessageScheduler: PersonalDebtMessageScheduler? = null,
        private val premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
        private val clientRepository: com.example.money.domain.repository.ClientRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DebtorsViewModel::class.java)) {
                return DebtorsViewModel(
                    debtorRepository,
                    debtReminderScheduler,
                    preferencesStore,
                    debtCalendarSyncService,
                    personalDebtMessageScheduler,
                    premiumFeatureGate,
                    clientRepository,
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
