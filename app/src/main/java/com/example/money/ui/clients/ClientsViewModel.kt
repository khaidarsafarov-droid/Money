package com.example.money.ui.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.calendar.DebtCalendarSyncService
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.domain.model.Client
import com.example.money.domain.model.Debtor
import com.example.money.domain.repository.ClientRepository
import com.example.money.domain.repository.DebtorRepository
import com.example.money.settings.AppMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ClientSort {
    NAME,
    DEBT,
    LAST_MEETING,
}

@OptIn(ExperimentalCoroutinesApi::class)
class ClientsViewModel(
    private val clientRepository: ClientRepository,
    private val debtorRepository: DebtorRepository,
    private val preferencesStore: MoneyPreferencesStore? = null,
    private val debtCalendarSyncService: DebtCalendarSyncService? = null,
    private val premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
) : ViewModel() {

    private val _accessEvents = kotlinx.coroutines.flow.MutableSharedFlow<com.example.money.domain.premium.AccessDecision>(
        extraBufferCapacity = 4,
    )
    val accessEvents = _accessEvents

    private val searchQuery = MutableStateFlow("")
    private val sort = MutableStateFlow(ClientSort.NAME)

    val query: StateFlow<String> = searchQuery
    val clientSort: StateFlow<ClientSort> = sort

    val clients: StateFlow<List<Client>> = combine(
        searchQuery.flatMapLatest { clientRepository.observeClients(it) },
        sort,
    ) { rows, selectedSort ->
        when (selectedSort) {
            ClientSort.NAME -> rows.sortedBy { it.name.lowercase() }
            ClientSort.DEBT -> rows.sortedByDescending { it.debtCents }
            ClientSort.LAST_MEETING -> rows.sortedWith(
                compareByDescending<Client> { it.lastMeetingAt ?: Long.MIN_VALUE }
                    .thenBy { it.name.lowercase() },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setSearch(value: String) {
        searchQuery.value = value
    }

    fun setSort(value: ClientSort) {
        sort.value = value
    }

    fun observeClient(id: Long) = clientRepository.observeClient(id)

    fun observeDebts(clientId: Long) = clientRepository.observeDebts(clientId)

    fun save(client: Client, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val gate = premiumFeatureGate
            if (gate != null && client.id == 0L) {
                val count = clientRepository.observeClients("").first().size
                val decision = gate.canCreateBusinessClient(
                    appMode = AppMode.PROFESSIONAL,
                    isNewClient = true,
                    activeClientCount = count,
                )
                if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                    _accessEvents.emit(decision)
                    return@launch
                }
            }
            onSaved(clientRepository.save(client))
        }
    }

    fun markMeeting(id: Long) {
        viewModelScope.launch {
            clientRepository.markMeeting(id)
        }
    }

    fun deleteClient(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            clientRepository.delete(id)
            onDone()
        }
    }

    fun restoreClient(id: Long) {
        viewModelScope.launch {
            clientRepository.restore(id)
        }
    }

    fun addDebt(
        client: Client,
        amountCents: Long,
        currencyCode: String,
        dateDue: Long,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            debtorRepository.addDebtor(
                Debtor(
                    name = client.name,
                    targetAmountCents = amountCents,
                    currency = currencyCode,
                    dateGiven = now,
                    dateDue = dateDue,
                    phone = client.phone,
                    email = client.email.orEmpty(),
                    clientId = client.id,
                    mode = AppMode.PROFESSIONAL,
                ),
            )
            onDone()
        }
    }

    suspend fun recordPayment(debtorId: Long, amountCents: Long): Long? {
        val paymentId = debtorRepository.recordDebtPayment(debtorId, amountCents, false) ?: return null
        refreshCalendar(debtorId)
        return paymentId
    }

    suspend fun undoPayment(debtorId: Long, paymentId: Long) {
        debtorRepository.undoDebtPayment(debtorId, paymentId)
        refreshCalendar(debtorId)
    }

    private suspend fun refreshCalendar(debtorId: Long) {
        val calendar = debtCalendarSyncService ?: return
        val prefs = preferencesStore ?: return
        val debtor = debtorRepository.getDebtorById(debtorId) ?: return
        val settings = prefs.calendarSettings.first()
        if (!settings.autoSyncEnabled && debtor.calendarEventId.isNullOrBlank()) return
        val profile = prefs.userProfile.first()
        val result = calendar.upsertDebtEvent(
            debtor = debtor,
            settings = settings,
            displayName = profile.resolvedDisplayName(calendar.defaultDisplayName()),
            markClosed = debtor.isPaid,
            force = true,
        )
        val latest = debtorRepository.getDebtorById(debtor.id) ?: return
        debtorRepository.updateDebtor(
            latest.copy(
                calendarEventId = result.eventId,
                calendarSyncFailed = result.failed,
            ),
            latest.affectsBalance,
        )
    }

    companion object {
        fun factory(
            clientRepository: ClientRepository,
            debtorRepository: DebtorRepository,
            preferencesStore: MoneyPreferencesStore? = null,
            debtCalendarSyncService: DebtCalendarSyncService? = null,
            premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ClientsViewModel(
                    clientRepository,
                    debtorRepository,
                    preferencesStore,
                    debtCalendarSyncService,
                    premiumFeatureGate,
                ) as T
        }
    }
}
