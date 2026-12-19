package com.example.money.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.MoneyApplication
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.settings.AppearanceSettings
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppearanceSettingsViewModel(
    private val preferencesStore: MoneyPreferencesStore,
) : ViewModel() {

    val settings: StateFlow<AppearanceSettings> = preferencesStore.appearanceSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppearanceSettings(),
    )

    private val _writeError = MutableStateFlow(false)
    val writeError: StateFlow<Boolean> = _writeError.asStateFlow()

    fun update(transform: (AppearanceSettings) -> AppearanceSettings) {
        viewModelScope.launch {
            try {
                preferencesStore.updateAppearanceSettings(transform)
                _writeError.value = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _writeError.value = true
            }
        }
    }

    class Factory(
        private val app: MoneyApplication,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AppearanceSettingsViewModel::class.java)) {
                return AppearanceSettingsViewModel(app.preferencesStore) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
