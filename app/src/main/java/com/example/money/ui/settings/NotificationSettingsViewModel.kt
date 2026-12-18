package com.example.money.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.MoneyApplication
import com.example.money.settings.PersonalBranchSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Settings-only model. One write reschedules reminders and auto-messages once.
 */
class NotificationSettingsViewModel(
    private val app: MoneyApplication,
) : ViewModel() {

    val settings: StateFlow<PersonalBranchSettings> = app.preferencesStore.personalBranchSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PersonalBranchSettings(),
    )

    fun update(transform: (PersonalBranchSettings) -> PersonalBranchSettings) {
        viewModelScope.launch {
            app.preferencesStore.updatePersonalBranchSettings(transform)
            app.syncPersonalDebtMessageSchedule()
            app.rescheduleDebtReminders()
        }
    }

    class Factory(
        private val app: MoneyApplication,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NotificationSettingsViewModel::class.java)) {
                return NotificationSettingsViewModel(app) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
