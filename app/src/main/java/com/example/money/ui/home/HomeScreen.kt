package com.example.money.ui.home

import com.example.money.domain.premium.isAdFree

import com.example.money.settings.WelcomePreferences

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.core.content.FileProvider
import com.example.money.domain.model.DebtType
import com.example.money.export.DebtHistoryShare
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.expandVertically
import com.example.money.ui.motion.MoneySharedHost
import com.example.money.ui.motion.PeakEndCelebration
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import com.example.money.ui.components.MoneyTooltipIconButton
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.example.money.ui.components.MoneyDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.SavingsGoal
import com.example.money.ui.budget.BudgetViewModel
import com.example.money.ui.components.MoneyButton
import com.example.money.ui.components.MoneyButtonPriority
import com.example.money.ui.components.MoneyExtendedFab
import com.example.money.ui.components.EmptyStateMessage
import com.example.money.ui.components.GoalListItem
import com.example.money.ui.components.SyncStatusIndicator
import com.example.money.domain.util.GlobalFinanceEngine
import com.example.money.domain.util.GoalPsychologyEngines
import com.example.money.ui.debtors.DebtListViewModel
import com.example.money.domain.model.DebtTab
import com.example.money.ui.debtors.DebtDueStatus
import com.example.money.domain.model.DebtorFilter
import com.example.money.ui.debtors.dueStatus
import com.example.money.ui.debtors.DebtorsViewModel
import com.example.money.ui.goal.GoalViewModel
import com.example.money.staged.StagedDeleteKind
import com.example.money.ui.notes.NoteViewModel
import com.example.money.settings.AppMode
import com.example.money.settings.CurrencyRegion
import com.example.money.settings.UserProfile
import androidx.compose.runtime.rememberCoroutineScope
import com.example.money.ui.theme.MoneySpacing
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.isTabletWidth
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.money.ui.util.HapticStrength
import com.example.money.ui.util.vibrate
import com.example.money.ui.util.vibrateShort
import com.example.money.ui.navigation.NotificationPermissionReason
import com.example.money.ui.theme.moneySubheadingStyle
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    launchConfig: HomeLaunchConfig = HomeLaunchConfig(),
    notificationsEnabled: Boolean = true,
    notificationPromptDismissed: Boolean = false,
    requestNotificationPermissionIfNeeded: (NotificationPermissionReason) -> Unit = {},
    onDismissNotificationPrompt: () -> Unit = {},
    onRequestCalendarPermission: () -> Unit = {},
    onOpenVoiceSettings: () -> Unit = {},
    onOpenAppLanguage: () -> Unit = {},
    onOpenAppearanceSettings: () -> Unit = {},
    onOpenPrivacySettings: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenAutopilotSettings: () -> Unit = {},
    onOpenCalendarSettings: () -> Unit = {},
    onOpenDebtNotificationSettings: () -> Unit = {},
    onOpenReminders: () -> Unit = onOpenDebtNotificationSettings,
    onOpenBetaTools: () -> Unit = {},
    onOpenBackupSettings: () -> Unit = {},
    onOpenSyncSettings: () -> Unit = {},
    onOpenGoalHub: () -> Unit = {},
    onOpenClients: () -> Unit = {},
    onOpenGoalDetail: (Long) -> Unit = {},
    onLaunchConfigConsumed: () -> Unit = {},
    onOpenPaywall: (com.example.money.domain.premium.PaywallSource) -> Unit = {},
    onOpenPremiumSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val debtorNotFoundMessage = stringResource(R.string.debtor_not_found)
    val calendarSyncFailedMessage = stringResource(R.string.calendar_sync_failed)
    val calendarRemovedMessage = stringResource(R.string.calendar_removed)
    val syncUrlCopiedMessage = stringResource(R.string.sync_web_url_copied)
    val autopilotAppliedTemplate = stringResource(R.string.autopilot_applied)
    val autopilotFailedMessage = stringResource(R.string.autopilot_apply_failed)
    val debtAdvanceSavedMessage = stringResource(R.string.msg_debt_advance_saved)
    val debtAdvanceFailedMessage = stringResource(R.string.error_debt_advance_failed)
    val paymentNeutralMessage = stringResource(R.string.msg_payment_neutral)
    val paymentFailedMessage = stringResource(R.string.error_payment_failed)
    val paymentDeletedMessage = stringResource(R.string.debt_history_delete_payment)
    val advanceDeletedMessage = stringResource(R.string.debt_history_delete_advance)
    val app = context.applicationContext as MoneyApplication

    val goalViewModel: GoalViewModel = viewModel(
        factory = GoalViewModel.Factory(app.goalRepository, app.container.premiumFeatureGate),
    )
    val budgetViewModel: BudgetViewModel = viewModel(
        factory = BudgetViewModel.Factory(app.budgetRepository),
    )
    val debtListViewModel: DebtListViewModel = viewModel(
        factory = DebtListViewModel.Factory(app.debtorRepository, app.preferencesStore),
    )
    val noteViewModel: NoteViewModel = viewModel(
        factory = NoteViewModel.Factory(app.noteRepository, app.applicationScope, app.container.premiumFeatureGate),
    )
    val debtorsViewModel: DebtorsViewModel = viewModel(
        factory = DebtorsViewModel.Factory(
            app.debtorRepository,
            app.debtReminderScheduler,
            app.preferencesStore,
            app.debtCalendarSyncService,
            app.personalDebtMessageScheduler,
            app.container.premiumFeatureGate,
            app.clientRepository,
        ),
    )

    val goals by goalViewModel.goals.collectAsStateWithLifecycle()
    val notes by noteViewModel.visibleNotes.collectAsStateWithLifecycle()
    val noteLines by noteViewModel.visibleLines.collectAsStateWithLifecycle()
    val currencyRegion by app.preferencesStore.currencyRegion.collectAsStateWithLifecycle(
        initialValue = CurrencyRegion.US,
    )
    val appMode by app.preferencesStore.appMode.collectAsStateWithLifecycle(
        initialValue = AppMode.PERSONAL,
    )
    SideEffect { Formatters.activeRegion = currencyRegion }
    val goalActions by goalViewModel.actions.collectAsStateWithLifecycle()
    val allDebtors by debtorsViewModel.allDebtorsList.collectAsStateWithLifecycle()
    val debtors by debtListViewModel.debtors.collectAsStateWithLifecycle()
    val debtTab by debtListViewModel.debtTab.collectAsStateWithLifecycle()
    val debtorFilter by debtListViewModel.filter.collectAsStateWithLifecycle()
    val debtSearchQuery by debtListViewModel.searchQuery.collectAsStateWithLifecycle()
    val debtSortMode by debtListViewModel.sortMode.collectAsStateWithLifecycle()
    val transfers by budgetViewModel.transfers.collectAsStateWithLifecycle()
    val expenses by budgetViewModel.expenses.collectAsStateWithLifecycle()
    val debtMetrics by debtorsViewModel.debtMetrics.collectAsStateWithLifecycle()
    val privacySettings by debtorsViewModel.privacySettings.collectAsStateWithLifecycle()
    val autopilotSettings by debtorsViewModel.autopilotSettings.collectAsStateWithLifecycle()
    val advisorMessages by debtorsViewModel.advisorMessages.collectAsStateWithLifecycle()
    val budgetSummary by budgetViewModel.budgetSummary.collectAsStateWithLifecycle()
    val availableBalanceCents = budgetSummary.availableBalanceCents
    val goalMetrics = remember(goals) { GlobalFinanceEngine.activeGoalMetrics(goals) }
    val userProfile by app.preferencesStore.userProfile.collectAsStateWithLifecycle(initialValue = UserProfile())
    val goalProgressPercent = remember(goalMetrics) {
        val pool = goalMetrics.totalAccumulatedCents + goalMetrics.totalRemainingToGoalCents
        if (pool <= 0L) 0 else ((goalMetrics.totalAccumulatedCents * 100L) / pool).toInt().coerceIn(0, 100)
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(launchConfig.initialTab.ordinal) }
    var lastAppliedLaunchSignature by rememberSaveable { mutableStateOf<String?>(null) }
    var homeSessionInitialized by rememberSaveable { mutableStateOf(false) }
    val showAddDebtorDialogState = remember { mutableStateOf(false) }
    var noteDebtDraft by remember { mutableStateOf<com.example.money.ui.notes.NoteDebtDraft?>(null) }
    var showAddDebtorDialog by showAddDebtorDialogState
    val editDebtorState = remember { mutableStateOf<Debtor?>(null) }
    var editDebtor by editDebtorState
    val showDebtPaymentDialogState = remember { mutableStateOf<Debtor?>(null) }
    var showDebtPaymentDialog by showDebtPaymentDialogState
    val historyDebtorState = remember { mutableStateOf<Debtor?>(null) }
    val debtPaymentPrefillCentsState = remember { mutableLongStateOf(0L) }
    var debtPaymentPrefillCents by debtPaymentPrefillCentsState
    val showTransferDialogState = remember { mutableStateOf(false) }
    var showTransferDialog by showTransferDialogState
    val showExpenseDialogState = remember { mutableStateOf(false) }
    var showExpenseDialog by showExpenseDialogState
    val goalExpenseTargetState = remember { mutableStateOf<SavingsGoal?>(null) }
    var goalExpenseTarget by goalExpenseTargetState
    val showGoalTransferDialogState = remember { mutableStateOf<SavingsGoal?>(null) }
    var showGoalTransferDialog by showGoalTransferDialogState
    val showAddGoalDialogState = remember { mutableStateOf(false) }
    var showAddGoalDialog by showAddGoalDialogState
    val progressLogGoalState = remember { mutableStateOf<SavingsGoal?>(null) }
    var progressLogGoal by progressLogGoalState
    val editGoalState = remember { mutableStateOf<SavingsGoal?>(null) }
    var editGoal by editGoalState
    val showAddSheetState = remember { mutableStateOf(false) }
    var showAddSheet by showAddSheetState
    var showDebtAddMenu by remember { mutableStateOf(false) }
    val showNoteFormState = remember { mutableStateOf(false) }
    var showNoteForm by showNoteFormState
    val openNoteIdState = rememberSaveable(
        saver = Saver(
            save = { state -> state.value },
            restore = { saved -> mutableStateOf(saved) },
        ),
    ) { mutableStateOf<Long?>(null) }
    var openNoteId by openNoteIdState
    val showCurrencyPickerState = remember { mutableStateOf(false) }
    var showCurrencyPicker by showCurrencyPickerState
    var addHighlight by remember { mutableStateOf(AddAction.Expense) }
    var addSheetActions by remember { mutableStateOf(AddAction.entries.toList()) }
    var showTopMenu by remember { mutableStateOf(false) }
    val showAdvisorSheetState = remember { mutableStateOf(false) }
    var showAdvisorSheet by showAdvisorSheetState
    val showIncomeIdeasState = remember { mutableStateOf(false) }
    var showIncomeIdeas by showIncomeIdeasState
    var showBetaTools by rememberSaveable { mutableStateOf(false) }
    val remindDebtorState = remember { mutableStateOf<Debtor?>(null) }
    var remindDebtor by remindDebtorState

    val personalBranchSettings by debtorsViewModel.personalBranchSettings.collectAsStateWithLifecycle()

    val celebrationDebtor by debtorsViewModel.celebrationDebtor.collectAsStateWithLifecycle()
    val entitlement by app.container.entitlementStore.state.collectAsStateWithLifecycle(
        initialValue = com.example.money.domain.premium.EntitlementState(),
    )
    val isAdFree = entitlement.isAdFree(System.currentTimeMillis())
    LaunchedEffect(isAdFree) {
        if (isAdFree) {
            app.container.adInterstitialController.clearLoadedAds()
        } else {
            app.container.adInterstitialController.preloadIfNeeded(isAdFree = false)
        }
    }
    var previousCompletedGoals by remember { mutableStateOf<Set<Long>?>(null) }
    var celebratedGoalIds by remember { mutableStateOf(emptySet<Long>()) }
    val completedGoalIds = goals.filter { it.isCompleted }.map { it.id }.toSet()
    LaunchedEffect(completedGoalIds) {
        val newly = com.example.money.ui.motion.MoneyMotionMath.newlyCompletedIds(
            previousCompletedGoals,
            completedGoalIds,
        )
        previousCompletedGoals = completedGoalIds
        if (newly.isNotEmpty()) celebratedGoalIds = newly
    }
    val pendingCalendarClose by debtorsViewModel.pendingCalendarClose.collectAsStateWithLifecycle()
    val calendarMessage by debtorsViewModel.calendarMessage.collectAsStateWithLifecycle()
    val showCheckIn by debtorsViewModel.showCheckIn.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val goalsListState = rememberLazyListState()
    val tabletListState = rememberLazyListState()
    var openDebtSearch by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val onAppModeChange: (AppMode) -> Unit = { mode ->
        scope.launch { app.preferencesStore.setAppMode(mode) }
    }
    var showWorkClients by rememberSaveable { mutableStateOf(false) }
    var lastDebtListTab by rememberSaveable { mutableStateOf(DebtTab.OwesMe) }
    val importFromPhoto = false
    var tabletSection by rememberSaveable {
        mutableStateOf(
            when (launchConfig.initialTab) {
                HomeTab.Home -> HomeSection.Home
                HomeTab.Goals -> HomeSection.Goals
                HomeTab.Debts -> HomeSection.Debts
                HomeTab.Notes -> HomeSection.Notes
                HomeTab.More -> HomeSection.Notes
            },
        )
    }
    var tabletSelection by remember { mutableStateOf<HomeListSelection>(HomeListSelection.Overview) }
    var highlightedDebtorId by remember { mutableStateOf<Long?>(null) }
    val contactHistoryTargetState = remember { mutableStateOf<Pair<String, String>?>(null) }
    var contactHistoryTarget by contactHistoryTargetState

    val openContactHistory: (String, String) -> Unit = { lookupKey, displayName ->
        contactHistoryTarget = lookupKey to displayName
    }
    val shareDebtHistory: (Debtor) -> Unit = { debtor ->
        scope.launch {
            runCatching { DebtHistoryShare.sharePersonHistory(context, allDebtors, debtor) }
        }
    }
    androidx.compose.runtime.LaunchedEffect(debtorsViewModel, goalViewModel, noteViewModel) {
        launch {
            debtorsViewModel.accessDecision.collect { decision ->
                if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                    onOpenPaywall(decision.source)
                    debtorsViewModel.consumeAccessDecision()
                }
            }
        }
        launch {
            goalViewModel.accessEvents.collect { decision ->
                if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                    onOpenPaywall(decision.source)
                }
            }
        }
        launch {
            noteViewModel.accessEvents.collect { decision ->
                if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                    onOpenPaywall(decision.source)
                }
            }
        }
    }

    suspend fun showMessage(message: String) {
        snackbarHostState.showSnackbar(message)
    }

    val debtorPaidMessage = stringResource(R.string.msg_debtor_paid)
    val undoController = rememberHomeUndoController(scope = scope, snackbarHostState = snackbarHostState)
    fun offerUndo(
        message: String? = null,
        start: () -> Unit = {},
        commit: () -> Unit = {},
        undo: () -> Unit,
    ) {
        if (message != null) undoController.offerUndo(message = message, start = start, commit = commit, undo = undo)
        else undoController.offerUndo(start = start, commit = commit, undo = undo)
    }
    fun deleteDebtorWithUndo(debtor: Debtor) {
        debtorsViewModel.stageDelete(debtor)
        app.stagedDeleteCoordinator.stage(StagedDeleteKind.DEBT, debtor.id)
    }
    fun deleteGoalWithUndo(goal: SavingsGoal) {
        goalViewModel.stageDelete(goal)
        app.stagedDeleteCoordinator.stage(StagedDeleteKind.GOAL, goal.id)
    }
    HomeStagedDeleteSnackbarEffect(
        app = app,
        snackbarGate = undoController.snackbarGate,
        snackbarHostState = snackbarHostState,
        debtorsViewModel = debtorsViewModel,
        goalViewModel = goalViewModel,
    )
    fun markDebtPaidWithUndo(debtor: Debtor) {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val paymentId = debtorsViewModel.markAsPaidReturningId(debtor.id) ?: return@launch
            offerUndo(
                message = debtorPaidMessage,
                undo = {
                    scope.launch { debtorsViewModel.undoPaymentSync(debtor.id, paymentId) }
                },
            )
        }
    }

    val welcomeMessage = stringResource(R.string.welcome_title)
    LaunchedEffect(userProfile.onboardingCompleted) {
        if (userProfile.onboardingCompleted && WelcomePreferences.shouldShowWelcome(context)) {
            WelcomePreferences.markWelcomeSeen(context)
            showMessage(welcomeMessage)
        }
    }

    LaunchedEffect(
        launchConfig.openExpenseDialog,
        launchConfig.openQuickAddDialog,
        launchConfig.openAddDebtDialog,
        launchConfig.initialTab,
        launchConfig.initialDebtTab,
        launchConfig.highlightDebtorId,
        launchConfig.openDebtPaymentForDebtorId,
        launchConfig.openWeeklyCheckIn,
        launchConfig.openQuickPaymentPicker,
    ) {
        if (!shouldApplyHomeLaunchConfig(launchConfig, lastAppliedLaunchSignature)) {
            return@LaunchedEffect
        }
        selectedTab = launchConfig.initialTab.ordinal
        tabletSection = when (launchConfig.initialTab) {
            HomeTab.Home -> HomeSection.Home
            HomeTab.Goals -> HomeSection.Goals
            HomeTab.Debts -> HomeSection.Debts
            HomeTab.Notes -> HomeSection.Notes
            HomeTab.More -> HomeSection.Notes
        }
        debtListViewModel.setDebtTab(launchConfig.initialDebtTab)

        if (launchConfig.openAddDebtDialog) {
            showAddDebtorDialog = true
        }

        if (launchConfig.openExpenseDialog || launchConfig.openQuickAddDialog) {
            showAddDebtorDialog = true
        }

        val targetDebtorId = launchConfig.openDebtPaymentForDebtorId
            ?: launchConfig.highlightDebtorId
        if (targetDebtorId != null) {
            val debtor = debtorsViewModel.getDebtorById(targetDebtorId)
            if (debtor != null) {
                debtListViewModel.setFilter(
                    when {
                        debtor.isPaid -> DebtorFilter.PAID
                        debtor.dueStatus() == DebtDueStatus.OVERDUE ->
                            DebtorFilter.OVERDUE
                        else -> DebtorFilter.ACTIVE
                    },
                )
                debtListViewModel.setDebtTab(DebtTab.forDebtType(debtor.debtType))
                highlightedDebtorId = targetDebtorId
                tabletSection = HomeSection.Debts
                tabletSelection = HomeListSelection.DebtorItem(debtor)
                if (launchConfig.openDebtPaymentForDebtorId != null && !debtor.isPaid) {
                    showDebtPaymentDialog = debtor
                }
            } else if (launchConfig.highlightDebtorId != null) {
                showMessage(debtorNotFoundMessage)
            }
        }

        if (launchConfig.openWeeklyCheckIn) {
            debtListViewModel.setDebtTab(DebtTab.IOwe)
        }

        if (launchConfig.openQuickPaymentPicker) {
            selectedTab = HomeTab.Debts.ordinal
            tabletSection = HomeSection.Debts
            val payable = allDebtors.filter { !it.isPaid && it.remainingAmountCents > 0L }
            when (payable.size) {
                0 -> showAddDebtorDialog = true
                1 -> showDebtPaymentDialog = payable.first()
                else -> Unit
            }
        }

        lastAppliedLaunchSignature = launchConfig.launchSignature()
        homeSessionInitialized = true
        onLaunchConfigConsumed()
    }

    LaunchedEffect(highlightedDebtorId, debtors) {
        val debtorId = highlightedDebtorId ?: return@LaunchedEffect
        val index = debtors.indexOfFirst { it.id == debtorId }
        if (index >= 0) {
            listState.animateScrollToItem(index + 2)
        }
    }

    LaunchedEffect(calendarMessage) {
        when (calendarMessage?.substringBefore('#')) {
            "calendar_failed" -> showMessage(calendarSyncFailedMessage)
            "calendar_removed" -> showMessage(calendarRemovedMessage)
        }
        if (calendarMessage != null) {
            debtorsViewModel.dismissCalendarMessage()
        }
    }

    val calendarSettings by debtorsViewModel.calendarSettings.collectAsStateWithLifecycle()
    var hasCalendarPermissions by remember {
        mutableStateOf(app.debtCalendarSyncService.hasPermissions())
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasCalendarPermissions = app.debtCalendarSyncService.hasPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(appMode) {
        showWorkClients = false
        if (homeSessionInitialized) return@LaunchedEffect
        if (launchConfig.highlightDebtorId == null && launchConfig.openDebtPaymentForDebtorId == null) {
            debtListViewModel.setFilter(DebtorFilter.ACTIVE)
        }
    }
    LaunchedEffect(hasCalendarPermissions, calendarSettings.autoSyncEnabled) {
        if (hasCalendarPermissions && calendarSettings.autoSyncEnabled) {
            debtorsViewModel.retryCalendarSyncIfNeeded()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = isTabletWidth(maxWidth)
        val syncState by app.syncService.connectionState.collectAsStateWithLifecycle()

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val page = HomeTab.entries.getOrElse(selectedTab) { HomeTab.Home }
        val backTarget = homeBackTarget(
            selectedTab = page,
            openNoteId = openNoteId,
            debtTab = debtTab,
            showWorkClients = showWorkClients,
            tablet = isTablet,
        )
        fun navigateHomeBack() {
            when (backTarget) {
                HomeBackTarget.None -> Unit
                HomeBackTarget.CloseNote -> openNoteId = null
                HomeBackTarget.NotesToMore -> selectedTab = HomeTab.More.ordinal
                HomeBackTarget.LeaveCalendar -> debtListViewModel.setDebtTab(lastDebtListTab)
                HomeBackTarget.LeaveWorkClients -> showWorkClients = false
                HomeBackTarget.TabToHome -> selectedTab = HomeTab.Home.ordinal
            }
        }
        val inWindowOverlayOpen = showAddSheet ||
            showDebtAddMenu ||
            historyDebtorState.value != null
        BackHandler(
            enabled = backTarget != HomeBackTarget.None && !inWindowOverlayOpen,
            onBack = ::navigateHomeBack,
        )
        LaunchedEffect(debtTab) {
            if (debtTab != DebtTab.Calendar) lastDebtListTab = debtTab
        }
        val topBar: @Composable () -> Unit = {
            HomeTopBar(
                page = page,
                openNoteId = openNoteId,
                showWorkClients = showWorkClients,
                debtTab = debtTab,
                backTarget = backTarget,
                onNavigateBack = ::navigateHomeBack,
                scrollBehavior = scrollBehavior,
                hideAmounts = privacySettings.hideAmounts,
                onToggleHideAmounts = {
                    scope.launch {
                        app.preferencesStore.updatePrivacySettings { it.copy(hideAmounts = !it.hideAmounts) }
                    }
                },
                isTablet = isTablet,
                onOpenSearch = {
                    if (selectedTab != HomeTab.Debts.ordinal) vibrate(context, HapticStrength.MEDIUM)
                    openDebtSearch = true
                    selectedTab = HomeTab.Debts.ordinal
                },
                onToggleCalendar = {
                    debtListViewModel.setDebtTab(
                        if (debtTab == DebtTab.Calendar) DebtTab.OwesMe else DebtTab.Calendar,
                    )
                },
                webSocketUrl = syncState.webSocketUrl,
                showTopMenu = showTopMenu,
                onShowTopMenuChange = { showTopMenu = it },
                onSyncUrlCopied = { scope.launch { showMessage(syncUrlCopiedMessage) } },
                hideGoalsChromeActions = page == HomeTab.Goals && goals.isEmpty(),
                appMode = appMode,
            )
        }

        val fab: @Composable () -> Unit = {
            HomeFab(
                isTablet = isTablet,
                tabletSection = tabletSection,
                selectedTab = selectedTab,
                listState = if (isTablet) tabletListState else listState,
                goalsListState = goalsListState,
                importFromPhoto = false,
                onAddDebtMenu = { showAddDebtorDialog = true },
                onAddDebtManual = { showAddDebtorDialog = true },
                onAddGoal = { showAddGoalDialog = true },
                onAddNote = { showAddDebtorDialog = true },
                onAddAnything = { showAddDebtorDialog = true },
            )
        }

        MoneySharedHost {
        if (isTablet) {
            TabletHomeLayout(
                isAdFree = isAdFree,
                nestedScrollConnection = scrollBehavior.nestedScrollConnection,
                section = tabletSection,
                onSectionChange = { section ->
                    if (section != tabletSection) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    if (section != HomeSection.Notes) openNoteId = null
                    tabletSection = section
                    selectedTab = when (section) {
                        HomeSection.Home -> HomeTab.Home.ordinal
                        HomeSection.Goals -> HomeTab.Goals.ordinal
                        HomeSection.Debts -> HomeTab.Debts.ordinal
                        HomeSection.Notes -> HomeTab.Notes.ordinal
                    }
                },
                selection = tabletSelection,
                onSelectionChange = { tabletSelection = it },
                syncState = syncState,
                snackbarHostState = snackbarHostState,
                topBar = topBar,
                floatingActionButton = fab,
                listState = tabletListState,
                goals = goals,
                goalActions = goalActions,
                debtors = debtors,
                allDebtors = allDebtors,
                debtTab = debtTab,
                onDebtTabChange = debtListViewModel::setDebtTab,
                debtorFilter = debtorFilter,
                onDebtorFilterChange = debtListViewModel::setFilter,
                debtSearchQuery = debtSearchQuery,
                onDebtSearchQueryChange = debtListViewModel::setSearchQuery,
                goalMetrics = goalMetrics,
                debtMetrics = debtMetrics,
                planProgressPercent = goalProgressPercent,
                onAddGoal = { showAddGoalDialog = true },
                onEditGoal = { editGoal = it },
                onOpenGoal = { onOpenGoalDetail(it.id) },
                onDeleteGoal = ::deleteGoalWithUndo,
                onGoalTransfer = { showGoalTransferDialog = it },
                onLogGoal = { progressLogGoal = it },
                onExpense = { goalExpenseTarget = it },
                onRemindDebtor = { debtor -> remindDebtor = debtor },
                onAddDebtPayment = { debtor ->
                    debtPaymentPrefillCents = 0L
                    showDebtPaymentDialog = debtor
                },
                onOpenDebtor = { historyDebtorState.value = it },
                onAccelerateDebtPayment = { debtor, prefillCents ->
                    debtPaymentPrefillCents = prefillCents
                    showDebtPaymentDialog = debtor
                },
                onMarkDebtPaid = ::markDebtPaidWithUndo,
                privacySettings = privacySettings,
                autopilotSettings = autopilotSettings,
                showCheckIn = showCheckIn,
                onDismissCheckIn = debtorsViewModel::dismissCheckIn,
                onOpenCheckIn = debtorsViewModel::openCheckIn,
                onOpenAdvisor = { showAdvisorSheet = true },
                onApplyAutopilot = {
                    scope.launch {
                        val plan = debtorsViewModel.applyMicroPaymentSync()
                        if (plan != null) {
                            showMessage(
                                autopilotAppliedTemplate.format(
                                    Formatters.currencyFromCents(
                                        plan.amountCents,
                                        hide = privacySettings.hideAmounts,
                                    ),
                                    plan.debtorName,
                                ),
                            )
                        } else {
                            showMessage(autopilotFailedMessage)
                        }
                    }
                },
                onOpenGoalHub = onOpenGoalHub,
                onOpenAppLanguage = onOpenAppLanguage,
                onOpenAppearanceSettings = onOpenAppearanceSettings,
                onOpenPrivacySettings = onOpenPrivacySettings,
                onOpenTrash = onOpenTrash,
                onOpenAutopilotSettings = onOpenAutopilotSettings,
                onOpenCalendarSettings = onOpenCalendarSettings,
                onOpenDebtNotificationSettings = onOpenDebtNotificationSettings,
                onOpenReminders = onOpenReminders,
                onOpenPremiumSettings = onOpenPremiumSettings,
                onOpenBackupSettings = onOpenBackupSettings,
                onOpenSyncSettings = onOpenSyncSettings,
                onOpenVoiceSettings = onOpenVoiceSettings,
                calendarPermissionGranted = hasCalendarPermissions,
                onRequestCalendarPermission = onRequestCalendarPermission,
                onOpenIncomeIdeas = { showIncomeIdeas = true },
                onOpenCurrency = { showCurrencyPicker = true },
                notes = notes,
                noteLines = noteLines,
                openNoteId = openNoteId,
                onOpenNote = { openNoteId = it },
                onCloseNote = { openNoteId = null },
                onUpdateNote = noteViewModel::updateNote,
                onSetMark = noteViewModel::setMark,
                onSetClosed = noteViewModel::setClosed,
                onDeleteNote = { id ->
                    openNoteId = null
                    offerUndo(
                        start = { noteViewModel.scheduleDeleteNote(id) },
                        undo = { noteViewModel.undoDeleteNote(id) },
                    )
                },
                onConvertNoteToDebt = { note, total ->
                    noteDebtDraft = com.example.money.ui.notes.NoteDebtDraft(note.title, total, note.body)
                    showAddDebtorDialog = true
                },
                onAddLine = noteViewModel::addLine,
                onUpdateLine = noteViewModel::updateLine,
                onDeleteLine = { noteId, lineId ->
                    offerUndo(
                        start = { noteViewModel.scheduleDeleteLine(noteId, lineId) },
                        undo = { noteViewModel.undoDeleteLine(lineId) },
                    )
                },
                onNoteTitleChange = noteViewModel::onTitleChange,
                onNoteBodyChange = noteViewModel::onBodyChange,
                onFlushNoteDraft = noteViewModel::flushDraft,
                noteDraftBlocksRemote = noteViewModel::hasUnsavedDraft,
                onEditDebtor = { editDebtor = it },
                onDeleteDebtor = ::deleteDebtorWithUndo,
                onViewContactHistory = { debtor ->
                    debtor.contactLookupKey?.let { key ->
                        openContactHistory(key, debtor.name)
                    }
                },
                onShareHistory = shareDebtHistory,
                onSyncCalendar = debtorsViewModel::syncDebtToCalendarManually,
                onRemoveCalendar = debtorsViewModel::removeDebtFromCalendarManually,
                onAddDebt = { showAddDebtorDialog = true },
                emptyDebtorsTitle = { filter -> emptyDebtorsTitle(filter) },
                appMode = appMode,
                onAppModeChange = onAppModeChange,
                onOpenClients = onOpenClients,
                showClients = showWorkClients,
                onToggleClients = { showWorkClients = !showWorkClients },
                debtSortMode = debtSortMode,
                onDebtSortModeChange = debtListViewModel::setSortMode,
            )
        } else {
            PhoneHomeLayout(
                isAdFree = isAdFree,
                snackbarHostState = snackbarHostState,
                nestedScrollConnection = scrollBehavior.nestedScrollConnection,
                topBar = topBar,
                floatingActionButton = fab,
                listState = listState,
                goalsListState = goalsListState,
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    if (tab != selectedTab) vibrate(context, HapticStrength.MEDIUM)
                    if (HomeTab.entries[tab] != HomeTab.Notes) openNoteId = null
                    selectedTab = tab
                },
                goals = goals,
                goalActions = goalActions,
                debtors = debtors,
                allDebtors = allDebtors,
                debtTab = debtTab,
                onDebtTabChange = debtListViewModel::setDebtTab,
                debtorFilter = debtorFilter,
                onDebtorFilterChange = debtListViewModel::setFilter,
                debtSearchQuery = debtSearchQuery,
                onDebtSearchQueryChange = debtListViewModel::setSearchQuery,
                goalMetrics = goalMetrics,
                debtMetrics = debtMetrics,
                planProgressPercent = goalProgressPercent,
                highlightedDebtorId = highlightedDebtorId,
                onAddGoal = { showAddGoalDialog = true },
                onEditGoal = { editGoal = it },
                onOpenGoal = { onOpenGoalDetail(it.id) },
                onDeleteGoal = ::deleteGoalWithUndo,
                onGoalTransfer = { showGoalTransferDialog = it },
                onLogGoal = { progressLogGoal = it },
                onExpense = { goalExpenseTarget = it },
                onRemindDebtor = { debtor -> remindDebtor = debtor },
                onAddDebtPayment = { debtor ->
                    debtPaymentPrefillCents = 0L
                    showDebtPaymentDialog = debtor
                },
                onOpenDebtor = { historyDebtorState.value = it },
                onAccelerateDebtPayment = { debtor, prefillCents ->
                    debtPaymentPrefillCents = prefillCents
                    showDebtPaymentDialog = debtor
                },
                onMarkDebtPaid = ::markDebtPaidWithUndo,
                onEditDebtor = { editDebtor = it },
                onDeleteDebtor = ::deleteDebtorWithUndo,
                onViewContactHistory = { debtor ->
                    debtor.contactLookupKey?.let { key ->
                        openContactHistory(key, debtor.name)
                    }
                },
                onShareHistory = shareDebtHistory,
                onSyncCalendar = debtorsViewModel::syncDebtToCalendarManually,
                onRemoveCalendar = debtorsViewModel::removeDebtFromCalendarManually,
                debtSortMode = debtSortMode,
                onDebtSortModeChange = debtListViewModel::setSortMode,
                transfers = transfers,
                expenses = expenses,
                onToggleHideAmounts = {
                    scope.launch {
                        app.preferencesStore.updatePrivacySettings { it.copy(hideAmounts = !it.hideAmounts) }
                    }
                },
                onAddExpense = { showExpenseDialog = true },
                onOpenVoiceSettings = onOpenVoiceSettings,
                onOpenAppLanguage = onOpenAppLanguage,
                onOpenAppearanceSettings = onOpenAppearanceSettings,
                onOpenPrivacySettings = onOpenPrivacySettings,
                onOpenTrash = onOpenTrash,
                onOpenAutopilotSettings = onOpenAutopilotSettings,
                onOpenCalendarSettings = onOpenCalendarSettings,
                onOpenDebtNotificationSettings = onOpenDebtNotificationSettings,
                onOpenReminders = onOpenReminders,
                onOpenPremiumSettings = onOpenPremiumSettings,
                onOpenBetaTools = {},
                onOpenBackupSettings = onOpenBackupSettings,
                onOpenSyncSettings = onOpenSyncSettings,
                onOpenIncomeIdeas = {},
                onOpenCurrency = { showCurrencyPicker = true },
                notes = notes,
                noteLines = noteLines,
                openNoteId = openNoteId,
                onOpenNote = { openNoteId = it },
                onCloseNote = { openNoteId = null },
                onUpdateNote = noteViewModel::updateNote,
                onSetMark = noteViewModel::setMark,
                onSetClosed = noteViewModel::setClosed,
                onDeleteNote = { id ->
                    openNoteId = null
                    offerUndo(
                        start = { noteViewModel.scheduleDeleteNote(id) },
                        undo = { noteViewModel.undoDeleteNote(id) },
                    )
                },
                onConvertNoteToDebt = { note, total ->
                    noteDebtDraft = com.example.money.ui.notes.NoteDebtDraft(note.title, total, note.body)
                    showAddDebtorDialog = true
                },
                onOpenGoalHub = onOpenGoalHub,
                onAddLine = noteViewModel::addLine,
                onUpdateLine = noteViewModel::updateLine,
                onDeleteLine = { noteId, lineId ->
                    offerUndo(
                        start = { noteViewModel.scheduleDeleteLine(noteId, lineId) },
                        undo = { noteViewModel.undoDeleteLine(lineId) },
                    )
                },
                onNoteTitleChange = noteViewModel::onTitleChange,
                onNoteBodyChange = noteViewModel::onBodyChange,
                onFlushNoteDraft = noteViewModel::flushDraft,
                noteDraftBlocksRemote = noteViewModel::hasUnsavedDraft,
                calendarPermissionGranted = hasCalendarPermissions,
                onRequestCalendarPermission = onRequestCalendarPermission,
                onAddDebt = { showAddDebtorDialog = true },
                notificationsEnabled = notificationsEnabled || notificationPromptDismissed,
                onRequestNotificationPermission = {
                    requestNotificationPermissionIfNeeded(NotificationPermissionReason.BANNER)
                },
                onDismissNotificationPrompt = onDismissNotificationPrompt,
                showCheckIn = showCheckIn,
                onDismissCheckIn = debtorsViewModel::dismissCheckIn,
                onOpenCheckIn = {},
                privacySettings = privacySettings,
                autopilotSettings = autopilotSettings,
                onOpenAdvisor = {},
                onApplyAutopilot = {
                    scope.launch {
                        val plan = debtorsViewModel.applyMicroPaymentSync()
                        if (plan != null) {
                            showMessage(
                                autopilotAppliedTemplate.format(
                                    Formatters.currencyFromCents(
                                        plan.amountCents,
                                        hide = privacySettings.hideAmounts,
                                    ),
                                    plan.debtorName,
                                ),
                            )
                        } else {
                            showMessage(autopilotFailedMessage)
                        }
                    }
                },
                scope = scope,
                emptyDebtorsTitle = { filter -> emptyDebtorsTitle(filter) },
                appMode = appMode,
                onAppModeChange = onAppModeChange,
                onOpenClients = onOpenClients,
                showClients = showWorkClients,
                onToggleClients = { showWorkClients = !showWorkClients },
                onImportCamera = null,
                onImportGallery = null,
                openDebtSearch = openDebtSearch,
                onDebtSearchOpened = { openDebtSearch = false },
            )
        }
        HomeMotionOverlay(
            historyDebtorState = historyDebtorState,
            allDebtors = allDebtors,
            hideAmounts = privacySettings.hideAmounts,
            onAddAdvance = { debtor, amountCents, givenAt, note ->
                scope.launch {
                    val ok = debtorsViewModel.addDebtAdvanceSync(debtor.id, amountCents, givenAt, note)
                    showMessage(if (ok) debtAdvanceSavedMessage else debtAdvanceFailedMessage)
                }
            },
            onAddPayment = { debtor, amountCents, paidAt ->
                scope.launch {
                    val capped = amountCents.coerceAtMost(debtor.remainingAmountCents)
                    if (capped <= 0L) {
                        showMessage(paymentFailedMessage)
                        return@launch
                    }
                    val paymentId = debtorsViewModel.recordPaymentSync(debtor.id, capped, false, paidAt)
                    if (paymentId != null) {
                        offerUndo(
                            message = paymentNeutralMessage,
                            undo = {
                                scope.launch { debtorsViewModel.undoPaymentSync(debtor.id, paymentId) }
                            },
                        )
                    } else {
                        showMessage(paymentFailedMessage)
                    }
                }
            },
            onRemind = { debtor -> remindDebtor = debtor },
            onEditDebtor = { debtor ->
                historyDebtorState.value = null
                editDebtor = debtor
            },
            onDeleteDebtor = { debtor ->
                historyDebtorState.value = null
                deleteDebtorWithUndo(debtor)
            },
            onCalendar = { debtor ->
                if (debtor.calendarEventId.isNullOrBlank()) {
                    debtorsViewModel.syncDebtToCalendarManually(debtor)
                } else {
                    debtorsViewModel.removeDebtFromCalendarManually(debtor)
                }
            },
            onViewContactHistory = { debtor ->
                debtor.contactLookupKey?.let { key -> openContactHistory(key, debtor.name) }
            },
            onUpdatePayment = { debtor, paymentId, amountCents, paidAt ->
                scope.launch {
                    val ok = debtorsViewModel.updatePaymentSync(debtor.id, paymentId, amountCents, paidAt)
                    showMessage(if (ok) paymentNeutralMessage else paymentFailedMessage)
                }
            },
            onDeletePayment = { debtor, paymentId ->
                scope.launch {
                    val snapshot = debtor.paymentHistory.find { it.id == paymentId }
                    debtorsViewModel.undoPaymentSync(debtor.id, paymentId)
                    if (snapshot != null) {
                        offerUndo(
                            message = paymentDeletedMessage,
                            undo = {
                                scope.launch {
                                    debtorsViewModel.restorePaymentSync(
                                        debtor.id,
                                        snapshot.amountCents,
                                        snapshot.paidAt,
                                        snapshot.affectsBalance,
                                    )
                                }
                            },
                        )
                    }
                }
            },
            onUpdateAdvance = { debtor, advanceId, amountCents, givenAt, note ->
                scope.launch {
                    val ok = debtorsViewModel.updateAdvanceSync(debtor.id, advanceId, amountCents, givenAt, note)
                    showMessage(if (ok) debtAdvanceSavedMessage else debtAdvanceFailedMessage)
                }
            },
            onDeleteAdvance = { debtor, advanceId ->
                scope.launch {
                    val snapshot = debtor.advances.find { it.id == advanceId }
                    val ok = debtorsViewModel.deleteAdvanceSync(debtor.id, advanceId)
                    if (ok && snapshot != null) {
                        offerUndo(
                            message = advanceDeletedMessage,
                            undo = {
                                scope.launch {
                                    debtorsViewModel.restoreAdvanceSync(
                                        debtor.id,
                                        snapshot.amountCents,
                                        snapshot.givenAt,
                                        snapshot.note,
                                    )
                                }
                            },
                        )
                    } else if (!ok) {
                        showMessage(debtAdvanceFailedMessage)
                    }
                }
            },
        )
        if (celebratedGoalIds.isNotEmpty()) {
            PeakEndCelebration(
                title = stringResource(R.string.celebration_goal_title),
                onFinished = { celebratedGoalIds = emptySet() },
            )
        }
        }
    }

    HomeDialogs(
        context = context,
        app = app,
        scope = scope,
        showMessage = ::showMessage,
        onPaymentRecorded = { debtor, paymentId ->
            offerUndo(
                message = paymentNeutralMessage,
                undo = {
                    scope.launch { debtorsViewModel.undoPaymentSync(debtor.id, paymentId) }
                },
            )
        },
        openContactHistory = openContactHistory,
        debtorsViewModel = debtorsViewModel,
        budgetViewModel = budgetViewModel,
        goalViewModel = goalViewModel,
        noteViewModel = noteViewModel,
        debtTab = debtTab,
        availableBalanceCents = availableBalanceCents,
        allDebtors = allDebtors,
        privacySettings = privacySettings,
        personalBranchSettings = personalBranchSettings,
        goals = goals,
        goalActions = goalActions,
        goalMetrics = goalMetrics,
        advisorMessages = advisorMessages,
        currencyRegion = currencyRegion,
        celebrationDebtor = celebrationDebtor,
        isAdFree = isAdFree,
        isOnboardingCompleted = userProfile.onboardingCompleted,
        pendingCalendarClose = pendingCalendarClose,
        addHighlight = addHighlight,
        addSheetActions = addSheetActions,
        showAddDebtorDialogState = showAddDebtorDialogState,
        editDebtorState = editDebtorState,
        contactHistoryTargetState = contactHistoryTargetState,
        remindDebtorState = remindDebtorState,
        showDebtPaymentDialogState = showDebtPaymentDialogState,
        debtPaymentPrefillCentsState = debtPaymentPrefillCentsState,
        showIncomeIdeasState = showIncomeIdeasState,
        showTransferDialogState = showTransferDialogState,
        showGoalTransferDialogState = showGoalTransferDialogState,
        showExpenseDialogState = showExpenseDialogState,
        goalExpenseTargetState = goalExpenseTargetState,
        showAddGoalDialogState = showAddGoalDialogState,
        progressLogGoalState = progressLogGoalState,
        editGoalState = editGoalState,
        showNoteFormState = showNoteFormState,
        openNoteIdState = openNoteIdState,
        showCurrencyPickerState = showCurrencyPickerState,
        showAddSheetState = showAddSheetState,
        showAdvisorSheetState = showAdvisorSheetState,
        noteDebtDraft = noteDebtDraft,
        onNoteDebtDraftConsumed = { noteDebtDraft = null },
        onDebtWithDueDateSaved = {
            requestNotificationPermissionIfNeeded(NotificationPermissionReason.FIRST_DUE_DEBT)
        },
        onPaymentFromAddSheet = {
            val unpaid = allDebtors.filter { !it.isPaid }
            when (unpaid.size) {
                0 -> showAddDebtorDialog = true
                1 -> {
                    debtPaymentPrefillCents = 0L
                    showDebtPaymentDialog = unpaid.first()
                }
                else -> {
                    debtPaymentPrefillCents = 0L
                    showDebtPaymentDialog = unpaid.first()
                }
            }
        },
        onPhotoFromAddSheet = {
            if (importFromPhoto) showDebtAddMenu = true else showAddDebtorDialog = true
        },
        appMode = appMode,
    )

    BackHandler(
        enabled = showAddSheet ||
            showDebtAddMenu ||
            historyDebtorState.value != null
    ) {
        when {
            showDebtAddMenu -> showDebtAddMenu = false
            showAddSheet -> showAddSheet = false
            historyDebtorState.value != null -> historyDebtorState.value = null
        }
    }
    }

}
