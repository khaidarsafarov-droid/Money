package com.example.money.ui.home

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.money.ui.motion.PeakEndCelebration
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.domain.model.DashboardGoalMetrics
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.GoalAction
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.GoalProgressResult
import com.example.money.domain.model.OverpaymentResult
import com.example.money.domain.model.SavingsGoal
import com.example.money.settings.CurrencyRegion
import com.example.money.settings.PersonalBranchSettings
import com.example.money.settings.PrivacySettings
import com.example.money.ui.budget.AddExpenseDialog
import com.example.money.ui.budget.AddTransferDialog
import com.example.money.ui.goal.GoalTopUpSheet
import com.example.money.ui.budget.BudgetActionResult
import com.example.money.ui.budget.BudgetViewModel
import com.example.money.ui.debtors.ContactDebtHistorySheet
import com.example.money.ui.debtors.DebtAdvisorBottomSheet
import com.example.money.ui.debtors.DebtCelebrationDialog
import com.example.money.ui.debtors.DebtMessageChannelSheet
import com.example.money.ui.debtors.DebtHistorySheet
import com.example.money.ui.debtors.DebtPaymentDialog
import com.example.money.domain.model.DebtTab
import com.example.money.ui.debtors.DebtorFormDialog
import com.example.money.ui.debtors.DebtorsViewModel
import com.example.money.ui.debtors.AdvisorChatMessage
import com.example.money.ui.debtors.IncomeIdeasDialog
import com.example.money.ui.goal.GoalFormDialog
import com.example.money.ui.goal.GoalProgressLogDialog
import com.example.money.ui.goal.GoalViewModel
import com.example.money.ui.notes.NoteFormDialog
import com.example.money.ui.notes.NoteViewModel
import com.example.money.ui.settings.CurrencyPickerDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun HomeDialogs(
    context: Context,
    app: MoneyApplication,
    scope: CoroutineScope,
    showMessage: suspend (String) -> Unit,
    onPaymentRecorded: (Debtor, Long) -> Unit = { _, _ -> },
    openContactHistory: (String, String) -> Unit,
    debtorsViewModel: DebtorsViewModel,
    budgetViewModel: BudgetViewModel,
    goalViewModel: GoalViewModel,
    noteViewModel: NoteViewModel,
    debtTab: DebtTab,
    availableBalanceCents: Long,
    allDebtors: List<Debtor>,
    privacySettings: PrivacySettings,
    personalBranchSettings: PersonalBranchSettings,
    goals: List<SavingsGoal>,
    goalActions: List<GoalAction>,
    goalMetrics: DashboardGoalMetrics,
    advisorMessages: List<AdvisorChatMessage>,
    currencyRegion: CurrencyRegion,
    celebrationDebtor: Debtor?,
    pendingCalendarClose: Debtor?,
    addHighlight: AddAction,
    addSheetActions: List<AddAction>,
    showAddDebtorDialogState: MutableState<Boolean>,
    editDebtorState: MutableState<Debtor?>,
    contactHistoryTargetState: MutableState<Pair<String, String>?>,
    remindDebtorState: MutableState<Debtor?>,
    showDebtPaymentDialogState: MutableState<Debtor?>,
    debtPaymentPrefillCentsState: MutableLongState,
    showIncomeIdeasState: MutableState<Boolean>,
    showTransferDialogState: MutableState<Boolean>,
    showGoalTransferDialogState: MutableState<SavingsGoal?>,
    showExpenseDialogState: MutableState<Boolean>,
    goalExpenseTargetState: MutableState<SavingsGoal?>,
    showAddGoalDialogState: MutableState<Boolean>,
    progressLogGoalState: MutableState<SavingsGoal?>,
    editGoalState: MutableState<SavingsGoal?>,
    showNoteFormState: MutableState<Boolean>,
    openNoteIdState: MutableState<Long?>,
    showCurrencyPickerState: MutableState<Boolean>,
    showAddSheetState: MutableState<Boolean>,
    showAdvisorSheetState: MutableState<Boolean>,
    noteDebtDraft: com.example.money.ui.notes.NoteDebtDraft? = null,
    onNoteDebtDraftConsumed: () -> Unit = {},
    onDebtWithDueDateSaved: () -> Unit = {},
    onPaymentFromAddSheet: () -> Unit = {},
    onPhotoFromAddSheet: () -> Unit = {},
) {
    var showAddDebtorDialog by showAddDebtorDialogState
    var chosenDebtType by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<DebtType?>(null) }
    var editDebtor by editDebtorState
    var contactHistoryTarget by contactHistoryTargetState
    var remindDebtor by remindDebtorState
    var showDebtPaymentDialog by showDebtPaymentDialogState
    var debtPaymentPrefillCents by debtPaymentPrefillCentsState
    var overpayment by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<OverpaymentPrompt?>(null)
    }
    var showIncomeIdeas by showIncomeIdeasState
    var showTransferDialog by showTransferDialogState
    var showGoalTransferDialog by showGoalTransferDialogState
    var showExpenseDialog by showExpenseDialogState
    var goalExpenseTarget by goalExpenseTargetState
    var showAddGoalDialog by showAddGoalDialogState
    var progressLogGoal by progressLogGoalState
    var editGoal by editGoalState
    var showNoteForm by showNoteFormState
    var openNoteId by openNoteIdState
    var showCurrencyPicker by showCurrencyPickerState
    var showAddSheet by showAddSheetState
    var showAdvisorSheet by showAdvisorSheetState

    if (pendingCalendarClose != null) {
        AlertDialog(
            onDismissRequest = { debtorsViewModel.dismissCalendarClosePrompt() },
            title = { Text(stringResource(R.string.calendar_close_title)) },
            text = { Text(stringResource(R.string.calendar_close_body)) },
            confirmButton = {
                TextButton(onClick = { debtorsViewModel.confirmRemoveCalendarEvent(remove = true) }) {
                    Text(stringResource(R.string.calendar_close_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { debtorsViewModel.confirmRemoveCalendarEvent(remove = false) }) {
                    Text(stringResource(R.string.calendar_close_keep_mark))
                }
            },
        )
    }

    if (showAddDebtorDialog) {
        val typeForNew = chosenDebtType ?: when (debtTab) {
            DebtTab.OwesMe -> DebtType.CREDITOR
            DebtTab.IOwe -> DebtType.DEBTOR
            DebtTab.Calendar -> DebtType.CREDITOR
        }
        DebtorFormDialog(
            debtType = typeForNew,
            onDebtTypeChange = { chosenDebtType = it },
            availableBalance = availableBalanceCents,
            allDebtors = allDebtors,
            initialName = noteDebtDraft?.name.orEmpty(),
            initialAmountCents = noteDebtDraft?.amountCents ?: 0L,
            initialNote = noteDebtDraft?.note.orEmpty(),
            hideAmounts = privacySettings.hideAmounts,
            onViewContactHistory = openContactHistory,
            onDismiss = {
                showAddDebtorDialog = false
                onNoteDebtDraftConsumed()
            },
            onConfirm = { name, amount, dateGiven, dateDue, affectsBalance, note, loanCategory, interestRateBps, contactLookupKey, contactUri, contactPhotoUri, phone, email, currencyCode ->
                debtorsViewModel.addDebtor(
                    name = name,
                    amountCents = amount,
                    dateGiven = dateGiven,
                    dateDue = dateDue,
                    debtType = typeForNew,
                    affectsBalance = affectsBalance,
                    note = note,
                    loanCategory = loanCategory,
                    interestRateBps = interestRateBps,
                    contactLookupKey = contactLookupKey,
                    contactUri = contactUri,
                    contactPhotoUri = contactPhotoUri,
                    phone = phone,
                    email = email,
                    currency = currencyCode,
                )
                showAddDebtorDialog = false
                onNoteDebtDraftConsumed()
                if (dateDue > 0L) onDebtWithDueDateSaved()
                scope.launch { showMessage(context.getString(R.string.msg_debtor_added)) }
            },
        )
    }
    editDebtor?.let { debtor ->
        DebtorFormDialog(
            debtType = debtor.debtType,
            existingDebtor = debtor,
            availableBalance = availableBalanceCents,
            allDebtors = allDebtors,
            hideAmounts = privacySettings.hideAmounts,
            onViewContactHistory = openContactHistory,
            onDismiss = { editDebtor = null },
            onConfirm = { name, amount, dateGiven, dateDue, affectsBalance, note, loanCategory, interestRateBps, contactLookupKey, contactUri, contactPhotoUri, phone, email, currencyCode ->
                debtorsViewModel.updateDebtor(
                    debtor = debtor,
                    name = name,
                    amountCents = amount,
                    dateGiven = dateGiven,
                    dateDue = dateDue,
                    affectsBalance = affectsBalance,
                    note = note,
                    loanCategory = loanCategory,
                    interestRateBps = interestRateBps,
                    contactLookupKey = contactLookupKey,
                    contactUri = contactUri,
                    contactPhotoUri = contactPhotoUri,
                    phone = phone,
                    email = email,
                    currency = currencyCode,
                )
                editDebtor = null
                if (dateDue > 0L) onDebtWithDueDateSaved()
                scope.launch { showMessage(context.getString(R.string.msg_debtor_updated)) }
            },
        )
    }
    contactHistoryTarget?.let { (lookupKey, displayName) ->
        ContactDebtHistorySheet(
            lookupKey = lookupKey,
            displayName = displayName,
            allDebtors = allDebtors,
            hideAmounts = privacySettings.hideAmounts,
            onDismiss = { contactHistoryTarget = null },
            onOpenDebt = { debtor ->
                contactHistoryTarget = null
                editDebtor = debtor
            },
        )
    }
    remindDebtor?.let { debtor ->
        DebtMessageChannelSheet(
            debtor = debtor,
            settings = personalBranchSettings,
            onDismiss = { remindDebtor = null },
        )
    }
    overpayment?.let { prompt ->
        val extraLabel = com.example.money.domain.util.Formatters.currencyFromCents(prompt.extraCents, prompt.currency)
        val remainingLabel = com.example.money.domain.util.Formatters.currencyFromCents(
            prompt.remainingCents,
            prompt.currency,
        )
        com.example.money.ui.debtors.OverpaymentSheet(
            extraLabel = extraLabel,
            remainingLabel = remainingLabel,
            onSettle = {
                val request = prompt
                overpayment = null
                scope.launch {
                    val result = debtorsViewModel.resolveOverpaymentSync(
                        debtorId = request.debtorId,
                        enteredCents = request.enteredCents,
                        openCounter = false,
                    )
                    showMessage(
                        context.getString(
                            if (result is OverpaymentResult.Rejected) {
                                R.string.error_payment_failed
                            } else {
                                R.string.msg_payment_neutral
                            },
                        ),
                    )
                }
            },
            onCounterDebt = {
                val request = prompt
                overpayment = null
                scope.launch {
                    val result = debtorsViewModel.resolveOverpaymentSync(
                        debtorId = request.debtorId,
                        enteredCents = request.enteredCents,
                        openCounter = true,
                    )
                    showMessage(
                        context.getString(
                            if (result is OverpaymentResult.Rejected) {
                                R.string.error_payment_failed
                            } else {
                                R.string.msg_payment_neutral
                            },
                        ),
                    )
                }
            },
            onDismiss = { overpayment = null },
        )
    }
    showDebtPaymentDialog?.let { debtor ->
        DebtPaymentDialog(
            debtor = debtor,
            availableBalance = availableBalanceCents,
            initialAmountCents = debtPaymentPrefillCents,
            hideAmounts = privacySettings.hideAmounts,
            onDismiss = {
                showDebtPaymentDialog = null
                debtPaymentPrefillCents = 0L
            },
            onOverpayment = { entered ->
                overpayment = OverpaymentPrompt(
                    debtorId = debtor.id,
                    enteredCents = entered,
                    extraCents = entered - debtor.remainingAmountCents,
                    currency = debtor.currency,
                    remainingCents = debtor.remainingAmountCents,
                )
                showDebtPaymentDialog = null
                debtPaymentPrefillCents = 0L
            },
            onConfirm = { amount, affectsBalance ->
                scope.launch {
                    val paymentId = debtorsViewModel.recordPaymentSync(debtor.id, amount, affectsBalance)
                    showDebtPaymentDialog = null
                    debtPaymentPrefillCents = 0L
                    if (paymentId != null) {
                        onPaymentRecorded(debtor, paymentId)
                    } else {
                        showMessage(context.getString(R.string.error_payment_failed))
                    }
                }
            },
        )
    }
    celebrationDebtor?.let { debtor ->
        var overlayDone by remember(debtor.id) { mutableStateOf(false) }
        if (!overlayDone) {
            PeakEndCelebration(
                title = stringResource(R.string.celebration_title),
                onFinished = { overlayDone = true },
            )
        } else {
            DebtCelebrationDialog(
                debtor = debtor,
                onDismiss = debtorsViewModel::dismissCelebration,
            )
        }
    }
    if (showIncomeIdeas) {
        IncomeIdeasDialog(
            debtors = allDebtors,
            hideAmounts = privacySettings.hideAmounts,
            onDismiss = { showIncomeIdeas = false },
        )
    }
    val recentCategories = budgetViewModel.monthCategorySpend.collectAsStateWithLifecycle().value
        .map { it.category }
        .filter { it.isNotBlank() }
    if (showTransferDialog) {
        AddTransferDialog(
            onDismiss = { showTransferDialog = false },
            onConfirm = { amount, date ->
                budgetViewModel.addDeposit(amount, date)
                showTransferDialog = false
                scope.launch { showMessage(context.getString(R.string.msg_transfer_added)) }
            },
        )
    }
    showGoalTransferDialog?.let { goal ->
        GoalTopUpSheet(
            goal = goal,
            hideAmounts = privacySettings.hideAmounts,
            onDismiss = { showGoalTransferDialog = null },
            onConfirm = { amount ->
                budgetViewModel.addGoalTransfer(goal.id, amount, System.currentTimeMillis()) { result ->
                    showGoalTransferDialog = null
                    scope.launch {
                        showMessage(
                            context.getString(
                                when (result) {
                                    BudgetActionResult.Success -> R.string.msg_goal_transfer_added
                                    BudgetActionResult.InsufficientFunds -> R.string.msg_insufficient_funds
                                    BudgetActionResult.Error -> R.string.msg_save_failed
                                },
                            ),
                        )
                    }
                }
            },
        )
    }
    val expenseGoal = goalExpenseTarget
    if (showExpenseDialog || expenseGoal != null) {
        AddExpenseDialog(
            recentCategories = recentCategories,
            titleRes = if (expenseGoal != null) {
                R.string.goal_expense_title
            } else {
                R.string.budget_new_expense_title
            },
            onDismiss = {
                showExpenseDialog = false
                goalExpenseTarget = null
            },
            onConfirm = { amount, category, date, note ->
                val goalId = expenseGoal?.id
                budgetViewModel.addExpense(amount, category, date, note, goalId) { result ->
                    showExpenseDialog = false
                    goalExpenseTarget = null
                    scope.launch {
                        showMessage(
                            context.getString(
                                when (result) {
                                    BudgetActionResult.Success ->
                                        if (goalId != null) {
                                            R.string.msg_goal_expense_added
                                        } else {
                                            R.string.msg_expense_added
                                        }
                                    BudgetActionResult.InsufficientFunds ->
                                        if (goalId != null) {
                                            R.string.msg_goal_insufficient
                                        } else {
                                            R.string.msg_insufficient_funds
                                        }
                                    BudgetActionResult.Error -> R.string.msg_save_failed
                                },
                            ),
                        )
                    }
                }
            },
        )
    }
    if (showAddGoalDialog) {
        GoalFormDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { name, kind, target, _, deadline ->
                goalViewModel.addGoal(name, target, deadline, kind)
                showAddGoalDialog = false
                scope.launch { showMessage(context.getString(R.string.msg_goal_added)) }
            },
        )
    }
    progressLogGoal?.let { goal ->
        GoalProgressLogDialog(
            goal = goal,
            hideAmounts = privacySettings.hideAmounts,
            onDismiss = { progressLogGoal = null },
            onSave = { amount, note, date ->
                progressLogGoal = null
                goalViewModel.logProgress(goal.id, amount, note, date) { result ->
                    scope.launch {
                        showMessage(
                            context.getString(
                                when (result) {
                                    GoalProgressResult.Saved -> R.string.goal_log_saved
                                    GoalProgressResult.Missing -> R.string.msg_save_failed
                                },
                            ),
                        )
                    }
                }
            },
        )
    }
    editGoal?.let { goal ->
        GoalFormDialog(
            existingGoal = goal,
            onDismiss = { editGoal = null },
            onConfirm = { name, kind, target, current, deadline ->
                goalViewModel.updateGoal(goal, name, target, current, deadline, kind)
                editGoal = null
                scope.launch { showMessage(context.getString(R.string.msg_goal_saved)) }
            },
        )
    }
    if (showNoteForm) {
        NoteFormDialog(
            onDismiss = { showNoteForm = false },
            onConfirm = { title, kind ->
                showNoteForm = false
                noteViewModel.addNote(title, kind) { id -> openNoteId = id }
            },
        )
    }
    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selected = currencyRegion,
            onDismiss = { showCurrencyPicker = false },
            onSelect = { region ->
                showCurrencyPicker = false
                scope.launch { app.preferencesStore.setCurrencyRegion(region) }
            },
        )
    }
    androidx.compose.animation.AnimatedVisibility(visible = showAddSheet) {
        androidx.compose.runtime.CompositionLocalProvider(
            com.example.money.ui.motion.LocalMoneyVisibility provides this,
        ) {
        AddActionSheet(
            highlighted = addHighlight,
            actions = addSheetActions,
            onDismiss = { showAddSheet = false },
            onExpense = { showExpenseDialog = true },
            onDeposit = { showTransferDialog = true },
            onDebt = { showAddDebtorDialog = true },
            onGoalContribution = {
                val goal = goals.firstOrNull { it.kind == GoalKind.MONEY && !it.isCompleted }
                if (goal != null) {
                    showGoalTransferDialog = goal
                } else {
                    showAddGoalDialog = true
                }
            },
            onNewGoal = { showAddGoalDialog = true },
            onPayment = onPaymentFromAddSheet,
            onNote = { showNoteForm = true },
            onPhoto = onPhotoFromAddSheet,
        )
        }
    }

    if (showAdvisorSheet) {
        val accumulatedCents = goalMetrics.totalAccumulatedCents
        val remainingCents = goalMetrics.totalRemainingToGoalCents
        DebtAdvisorBottomSheet(
            debts = allDebtors,
            messages = advisorMessages,
            onPromptSelected = { promptId ->
                debtorsViewModel.askAdvisor(
                    promptId = promptId,
                    totalAccumulatedCents = accumulatedCents,
                    remainingToGoalCents = remainingCents,
                )
            },
            onFreeText = { text ->
                debtorsViewModel.askAdvisorFreeText(
                    text = text,
                    totalAccumulatedCents = accumulatedCents,
                    remainingToGoalCents = remainingCents,
                )
            },
            onClearHistory = debtorsViewModel::clearAdvisorHistory,
            onDismiss = { showAdvisorSheet = false },
        )
    }
}

private data class OverpaymentPrompt(
    val debtorId: Long,
    val enteredCents: Long,
    val extraCents: Long,
    val currency: String,
    val remainingCents: Long,
)
