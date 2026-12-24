package com.example.money.ui.goal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.GoalProgressResult
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.util.GoalProgress
import com.example.money.settings.PrivacySettings
import com.example.money.staged.StagedDeleteKind
import com.example.money.ui.budget.AddExpenseDialog
import com.example.money.ui.budget.AddTransferDialog
import com.example.money.ui.budget.BudgetActionResult
import com.example.money.ui.budget.BudgetViewModel
import com.example.money.ui.components.CircleActionButton
import com.example.money.ui.components.GoalStatusBadge
import com.example.money.ui.components.HistoryTransactionKind
import com.example.money.ui.components.HistoryTransactionRow
import com.example.money.ui.util.localizedCategoryLabel
import com.example.money.ui.motion.PeakEndCelebration
import com.example.money.ui.motion.goalSharedKey
import com.example.money.ui.motion.moneySharedBounds
import com.example.money.ui.theme.moneyGoalBrush
import com.example.money.domain.util.Formatters
import kotlinx.coroutines.launch

private data class GoalDetailLoad(
    val ready: Boolean = false,
    val goal: SavingsGoal? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    goalId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val goalViewModel: GoalViewModel = viewModel(
        factory = GoalViewModel.Factory(app.goalRepository),
    )
    val budgetViewModel: BudgetViewModel = viewModel(
        factory = BudgetViewModel.Factory(app.budgetRepository),
    )
    val actions by goalViewModel.actions.collectAsStateWithLifecycle()
    val transfers by budgetViewModel.transfers.collectAsStateWithLifecycle()
    val expenses by budgetViewModel.expenses.collectAsStateWithLifecycle()
    val privacySettings by app.preferencesStore.privacySettings.collectAsStateWithLifecycle(
        initialValue = PrivacySettings(),
    )
    val hideAmounts = privacySettings.hideAmounts
    val recentCategories = budgetViewModel.monthCategorySpend.collectAsStateWithLifecycle().value
        .map { it.category }
        .filter { it.isNotBlank() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val load by produceState(initialValue = GoalDetailLoad(), goalId) {
        app.goalRepository.observeGoal(goalId).collect { goal ->
            value = GoalDetailLoad(ready = true, goal = goal)
        }
    }
    val goal = load.goal
    var showEdit by remember { mutableStateOf(false) }
    var showTransfer by remember { mutableStateOf(false) }
    var showExpense by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var previousCompleted by remember { mutableStateOf<Boolean?>(null) }
    var showGoalCelebration by remember { mutableStateOf(false) }
    LaunchedEffect(goal?.isCompleted) {
        val completed = goal?.isCompleted == true
        if (previousCompleted == false && completed) {
            showGoalCelebration = true
        }
        if (goal != null) previousCompleted = completed
    }

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = goal?.name ?: stringResource(R.string.tablet_detail_goal),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (goal != null) {
                        TextButton(onClick = { showEdit = true }) {
                            Text(stringResource(R.string.action_edit))
                        }
                        IconButton(onClick = { showDelete = true }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        when {
            !load.ready -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            goal == null -> {
                Text(
                    text = stringResource(R.string.goal_missing),
                    modifier = Modifier
                        .padding(padding)
                        .padding(16.dp),
                )
            }
            else -> {
                val isDeadlinePassed = goal.deadlineMillis != null &&
                    GoalProgress.isDeadlinePassed(goal.deadlineMillis) &&
                    !goal.isCompleted
                val history = goalHistoryItems(
                    goalId = goal.id,
                    transfers = transfers,
                    expenses = expenses,
                    actions = actions,
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .moneySharedBounds(goalSharedKey(goal.id))
                            .background(moneyGoalBrush(goal.name.hashCode())),
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GoalStatusBadge(
                                label = when {
                                    goal.isCompleted -> stringResource(R.string.goal_status_completed)
                                    isDeadlinePassed -> stringResource(R.string.goal_deadline_passed_short)
                                    else -> stringResource(R.string.goal_status_active)
                                },
                                isCompleted = goal.isCompleted,
                                isOverdue = isDeadlinePassed,
                            )
                            Text(
                                text = if (goal.kind == GoalKind.MONEY) {
                                    stringResource(R.string.goal_kind_money)
                                } else {
                                    stringResource(R.string.goal_kind_action)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (goal.kind == GoalKind.MONEY && goal.isOverAchieved) {
                            Text(
                                text = stringResource(
                                    R.string.goal_over_achieved,
                                    Formatters.currencyFromCents(goal.surplusAmountCents, goal.currency, hide = hideAmounts),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            if (goal.kind == GoalKind.MONEY && !goal.isCompleted) {
                                CircleActionButton(
                                    label = stringResource(R.string.goal_action_transfer),
                                    icon = Icons.Outlined.SwapHoriz,
                                    onClick = { showTransfer = true },
                                )
                            }
                            if (goal.kind == GoalKind.MONEY) {
                                CircleActionButton(
                                    label = stringResource(R.string.goal_action_expense),
                                    icon = Icons.Outlined.Payments,
                                    onClick = { showExpense = true },
                                )
                            }
                            CircleActionButton(
                                label = stringResource(R.string.goal_log_button),
                                icon = Icons.Outlined.EditNote,
                                onClick = { showLog = true },
                            )
                        }
                        GoalActionsPanel(
                            goal = goal,
                            actions = actions.filter { it.goalId == goal.id },
                            hideAmounts = hideAmounts,
                            onAddAction = { title, occurredAt ->
                                goalViewModel.addAction(goal.id, title, occurredAt = occurredAt)
                            },
                            onToggleAction = { action, completed ->
                                goalViewModel.setActionCompleted(action.id, completed)
                            },
                            onDeleteAction = { action -> goalViewModel.deleteAction(action.id) },
                        )
                        Text(
                            text = stringResource(R.string.goal_history_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (history.isEmpty()) {
                            Text(
                                text = stringResource(R.string.goal_history_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            history.forEach { item ->
                                GoalHistoryRow(item = item, hideAmounts = hideAmounts, currency = goal.currency)
                            }
                        }
                    }
                }
            }
        }
    }

    val goalSavedMessage = stringResource(R.string.msg_goal_saved)
    val goalTransferAddedMessage = stringResource(R.string.msg_goal_transfer_added)
    val insufficientFundsMessage = stringResource(R.string.msg_insufficient_funds)
    val saveFailedMessage = stringResource(R.string.msg_save_failed)
    val goalExpenseAddedMessage = stringResource(R.string.msg_goal_expense_added)
    val goalInsufficientMessage = stringResource(R.string.msg_goal_insufficient)
    val goalLogSavedMessage = stringResource(R.string.goal_log_saved)
    if (showEdit && goal != null) {
        GoalFormDialog(
            existingGoal = goal,
            onDismiss = { showEdit = false },
            onConfirm = { name, kind, target, current, deadline ->
                goalViewModel.updateGoal(goal, name, target, current, deadline, kind)
                showEdit = false
                showMessage(goalSavedMessage)
            },
        )
    }
    if (showTransfer && goal != null) {
        AddTransferDialog(
            goalRemainingCents = goal.remainingAmountCents,
            onDismiss = { showTransfer = false },
            onConfirm = { amount, date ->
                budgetViewModel.addGoalTransfer(goal.id, amount, date) { result ->
                    showTransfer = false
                    showMessage(
                        when (result) {
                            BudgetActionResult.Success -> goalTransferAddedMessage
                            BudgetActionResult.InsufficientFunds -> insufficientFundsMessage
                            BudgetActionResult.Error -> saveFailedMessage
                        },
                    )
                }
            },
        )
    }
    if (showExpense && goal != null) {
        AddExpenseDialog(
            recentCategories = recentCategories,
            titleRes = R.string.goal_expense_title,
            onDismiss = { showExpense = false },
            onConfirm = { amount, category, date, note ->
                budgetViewModel.addExpense(amount, category, date, note, goal.id) { result ->
                    showExpense = false
                    showMessage(
                        when (result) {
                            BudgetActionResult.Success -> goalExpenseAddedMessage
                            BudgetActionResult.InsufficientFunds -> goalInsufficientMessage
                            BudgetActionResult.Error -> saveFailedMessage
                        },
                    )
                }
            },
        )
    }
    if (showLog && goal != null) {
        GoalProgressLogDialog(
            goal = goal,
            hideAmounts = hideAmounts,
            onDismiss = { showLog = false },
            onSave = { amount, note, date ->
                showLog = false
                goalViewModel.logProgress(goal.id, amount, note, date) { result ->
                    showMessage(
                        when (result) {
                            GoalProgressResult.Saved -> goalLogSavedMessage
                            GoalProgressResult.Missing -> saveFailedMessage
                        },
                    )
                }
            },
        )
    }
    if (showDelete && goal != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.delete_goal_title)) },
            text = { Text(stringResource(R.string.delete_goal_message, goal.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        goalViewModel.stageDelete(goal)
                        app.stagedDeleteCoordinator.stage(StagedDeleteKind.GOAL, goal.id)
                        showDelete = false
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (showGoalCelebration) {
        PeakEndCelebration(
            title = stringResource(R.string.celebration_goal_title),
            onFinished = { showGoalCelebration = false },
        )
    }
    }
}

@Composable
private fun GoalHistoryRow(
    item: GoalHistoryItem,
    hideAmounts: Boolean,
    currency: String,
) {
    val typeLabel = stringResource(
        when (item.kind) {
            GoalHistoryKind.TRANSFER -> R.string.goal_action_transfer
            GoalHistoryKind.EXPENSE -> R.string.goal_action_expense
            GoalHistoryKind.ACTION -> R.string.goal_log_button
        },
    )
    val title = when (item.kind) {
        GoalHistoryKind.EXPENSE -> localizedCategoryLabel(item.title).ifBlank { typeLabel }
        else -> item.title.ifBlank { typeLabel }
    }
    val formatted = item.amountCents?.let { cents ->
        Formatters.currencyFromCents(cents, currency, hide = hideAmounts)
    }
    val amount = when {
        formatted == null -> null
        hideAmounts -> formatted
        item.kind == GoalHistoryKind.EXPENSE -> "−$formatted"
        item.kind == GoalHistoryKind.TRANSFER -> "+$formatted"
        else -> formatted
    }
    val kind = when (item.kind) {
        GoalHistoryKind.TRANSFER -> HistoryTransactionKind.TRANSFER
        GoalHistoryKind.EXPENSE -> HistoryTransactionKind.EXPENSE
        GoalHistoryKind.ACTION -> HistoryTransactionKind.GOAL
    }
    HistoryTransactionRow(
        title = title,
        subtitle = "$typeLabel · ${Formatters.shortDate(item.at)}",
        amount = amount,
        kind = kind,
        horizontalPadding = 0.dp,
    )
}
