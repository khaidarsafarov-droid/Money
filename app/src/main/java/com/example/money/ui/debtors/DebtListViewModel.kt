package com.example.money.ui.debtors

import com.example.money.domain.model.DebtorSort

import com.example.money.domain.model.DebtorSortMode

import com.example.money.domain.model.DebtorFilter

import com.example.money.domain.model.DebtTab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.domain.model.Debtor
import com.example.money.domain.repository.DebtorRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** List presentation state — tab, filter, search, and SQL-backed debtor list. */
@OptIn(ExperimentalCoroutinesApi::class)
class DebtListViewModel(
    private val debtorRepository: DebtorRepository,
    private val preferencesStore: MoneyPreferencesStore,
) : ViewModel() {

    private val _debtTab = MutableStateFlow(DebtTab.OwesMe)
    val debtTab: StateFlow<DebtTab> = _debtTab.asStateFlow()

    private val _filter = MutableStateFlow(DebtorFilter.ACTIVE)
    val filter: StateFlow<DebtorFilter> = _filter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortMode = MutableStateFlow(DebtorSortMode.DUE_DATE)
    val sortMode: StateFlow<DebtorSortMode> = _sortMode.asStateFlow()

    val extraMonthlyCents: StateFlow<Long> = preferencesStore.extraMonthlyCents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0L,
    )

    val allDebtorsList: StateFlow<List<Debtor>> = debtorRepository.getAllDebtors().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val debtors: StateFlow<List<Debtor>> = combine(_debtTab, _filter, _searchQuery, _sortMode) { tab, filter, query, sort ->
        FilterQuery(tab, filter, query, sort)
    }.flatMapLatest { request ->
        debtorRepository.observeFilteredDebtors(request.tab, request.filter, request.query).map { rows ->
            DebtorSort.sort(rows, mode = request.sort)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun setDebtTab(tab: DebtTab) {
        _debtTab.value = tab
    }

    fun setFilter(filter: DebtorFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortMode(mode: DebtorSortMode) {
        _sortMode.value = mode
    }

    private data class FilterQuery(
        val tab: DebtTab,
        val filter: DebtorFilter,
        val query: String,
        val sort: DebtorSortMode,
    )

    fun setExtraMonthlyCents(cents: Long) {
        viewModelScope.launch {
            preferencesStore.setExtraMonthlyCents(cents)
        }
    }

    class Factory(
        private val debtorRepository: DebtorRepository,
        private val preferencesStore: MoneyPreferencesStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DebtListViewModel::class.java)) {
                return DebtListViewModel(debtorRepository, preferencesStore) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
