package com.example.money.ui.goal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.GoalProgressResult
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.repository.GoalRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GoalViewModel(
    private val goalRepository: GoalRepository,
    private val premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
) : ViewModel() {

    private val _accessEvents = kotlinx.coroutines.flow.MutableSharedFlow<com.example.money.domain.premium.AccessDecision>(
        extraBufferCapacity = 4,
    )
    val accessEvents = _accessEvents

    val goals: StateFlow<List<SavingsGoal>> = goalRepository.observeAllGoals()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val actions: StateFlow<List<GoalAction>> = goalRepository.observeActions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val activeGoals: StateFlow<List<SavingsGoal>> = goals
        .map { list -> list.filter { !it.isCompleted } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun addGoal(
        name: String,
        targetAmountCents: Long,
        deadlineMillis: Long? = null,
        kind: GoalKind = GoalKind.MONEY,
        currentAmountCents: Long = 0L,
    ) {
        viewModelScope.launch {
            val gate = premiumFeatureGate
            if (gate != null) {
                val activeCount = goals.value.count { !it.isCompleted }
                val decision = gate.canCreateGoal(isNewGoal = true, activeGoalCount = activeCount)
                if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                    _accessEvents.emit(decision)
                    return@launch
                }
            }
            val goalId = goalRepository.addGoal(
                name = name,
                targetAmountCents = targetAmountCents,
                deadlineMillis = deadlineMillis,
                kind = kind,
                currency = com.example.money.domain.util.Formatters.activeRegion.currencyCode,
            )
            if (kind == GoalKind.MONEY && currentAmountCents > 0L) {
                goalRepository.recordProgress(
                    goalId = goalId,
                    amountCents = currentAmountCents,
                    note = "",
                    occurredAt = System.currentTimeMillis(),
                )
            }
        }
    }

    fun updateGoal(
        goal: SavingsGoal,
        name: String,
        targetAmountCents: Long,
        currentAmountCents: Long,
        deadlineMillis: Long?,
        kind: GoalKind = goal.kind,
    ) {
        viewModelScope.launch {
            goalRepository.updateGoal(
                goal.copy(
                    name = name.trim(),
                    targetAmountCents = targetAmountCents,
                    currentAmountCents = currentAmountCents,
                    deadlineMillis = deadlineMillis,
                    kind = kind,
                ),
            )
        }
    }

    fun logProgress(
        goalId: Long,
        amountCents: Long?,
        note: String,
        occurredAt: Long,
        onResult: (GoalProgressResult) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = try {
                goalRepository.recordProgress(goalId, amountCents, note, occurredAt)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                GoalProgressResult.Missing
            }
            onResult(result)
        }
    }

    fun addAction(
        goalId: Long,
        title: String,
        completed: Boolean = false,
        occurredAt: Long = System.currentTimeMillis(),
    ) {
        viewModelScope.launch {
            goalRepository.addAction(goalId, title, completed, occurredAt)
        }
    }

    fun setActionCompleted(actionId: Long, completed: Boolean) {
        viewModelScope.launch {
            goalRepository.setActionCompleted(actionId, completed)
        }
    }

    fun deleteAction(actionId: Long) {
        viewModelScope.launch {
            goalRepository.deleteAction(actionId)
        }
    }

    fun deleteGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            goalRepository.deleteGoal(goal)
        }
    }

    fun stageDelete(goal: SavingsGoal) {
        goalRepository.stageDelete(goal)
    }

    fun unstageDelete(id: Long) {
        goalRepository.unstageDelete(id)
    }

    fun hasStagedDeletes(): Boolean = goalRepository.hasStagedDeletes()

    fun commitDelete(goal: SavingsGoal) {
        viewModelScope.launch {
            goalRepository.deleteGoal(goal)
            goalRepository.unstageDelete(goal.id)
        }
    }

    fun commitStagedDeletes() {
        goalRepository.stagedGoals().forEach { commitDelete(it) }
    }

    class Factory(
        private val goalRepository: GoalRepository,
        private val premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GoalViewModel::class.java)) {
                return GoalViewModel(goalRepository, premiumFeatureGate) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
