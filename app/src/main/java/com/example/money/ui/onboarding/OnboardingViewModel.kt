package com.example.money.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.data.datastore.MoneyPreferencesStore
import com.example.money.settings.AppMode
import com.example.money.settings.CurrencyRegion
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OnboardingDraft(
    val firstName: String = "",
    val lastName: String = "",
    val currency: CurrencyRegion = CurrencyRegion.US,
    val appMode: AppMode = AppMode.PERSONAL,
)

/** Joins a first and last name into the single stored display name. */
internal fun combinePersonName(firstName: String, lastName: String): String =
    listOf(firstName.trim(), lastName.trim()).filter { it.isNotEmpty() }.joinToString(" ")

/** First name is enough to continue. Last name stays optional. */
internal fun onboardingCanContinue(draft: OnboardingDraft): Boolean =
    isPersonNamePart(draft.firstName, required = true) &&
        isPersonNamePart(draft.lastName, required = false)

/** A required part must be a real name. A blank optional part is accepted. */
internal fun isPersonNamePart(value: String, required: Boolean): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return !required
    return trimmed.length >= 2 && trimmed.all { it.isLetter() || it == ' ' || it == '-' || it == '\'' }
}

class OnboardingViewModel(
    private val preferencesStore: MoneyPreferencesStore,
) : ViewModel() {

    private val _draft = MutableStateFlow(
        OnboardingDraft(currency = CurrencyRegion.fromLocale()),
    )
    val draft: StateFlow<OnboardingDraft> = _draft.asStateFlow()

    val canContinue: StateFlow<Boolean> = _draft
        .map { true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true,
        )

    fun updateFirstName(name: String) {
        _draft.value = _draft.value.copy(firstName = name)
    }

    fun updateLastName(name: String) {
        _draft.value = _draft.value.copy(lastName = name)
    }

    fun updateCurrency(region: CurrencyRegion) {
        _draft.value = _draft.value.copy(currency = region)
    }

    fun updateAppMode(mode: AppMode) {
        _draft.value = _draft.value.copy(appMode = mode)
    }

    /** Saves the name, currency, and mode chosen during first launch. */
    fun complete(onFinished: () -> Unit) {
        val draft = _draft.value
        val name = combinePersonName(draft.firstName, draft.lastName)
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (name.isNotBlank()) {
                    preferencesStore.updateUserProfile { current ->
                        current.copy(
                            displayName = name,
                            onboardingCompleted = true,
                        )
                    }
                } else {
                    preferencesStore.updateUserProfile { current ->
                        current.copy(onboardingCompleted = true)
                    }
                }
                preferencesStore.setCurrencyRegion(draft.currency)
                preferencesStore.setAppMode(AppMode.PERSONAL)
            }
            onFinished()
        }
    }

    /** Finishes first launch without changing a name or stored answers. */
    fun skip(onFinished: () -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                preferencesStore.updateUserProfile { current ->
                    current.copy(onboardingCompleted = true)
                }
                preferencesStore.setCurrencyRegion(_draft.value.currency)
                preferencesStore.setAppMode(AppMode.PERSONAL)
            }
            onFinished()
        }
    }

    class Factory(
        private val preferencesStore: MoneyPreferencesStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(OnboardingViewModel::class.java)) {
                return OnboardingViewModel(preferencesStore) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
