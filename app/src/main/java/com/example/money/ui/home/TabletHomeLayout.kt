package com.example.money.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.money.ui.components.MoneyDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.DashboardDebtMetrics
import com.example.money.domain.model.DashboardGoalMetrics
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.FinanceNote
import com.example.money.domain.model.FinanceNoteLine
import com.example.money.domain.model.NoteMark
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.sync.SyncConnectionState
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.People
import com.example.money.ui.components.MoneyEmptyState
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled
import com.example.money.ui.notes.NotesPage
import com.example.money.ui.components.GoalsSectionSummary
import com.example.money.ui.components.HomePreviewCards
import com.example.money.ui.components.SyncStatusIndicator
import com.example.money.domain.model.DebtTab
import com.example.money.domain.util.GoalProgress
import com.example.money.settings.AppMode
import com.example.money.settings.AutopilotSettings
import com.example.money.settings.PrivacySettings
import com.example.money.ui.debtors.DebtCalendarTab
import com.example.money.ui.debtors.DebtCheckInSheet
import com.example.money.ui.debtors.DebtFilterAndSearch
import com.example.money.ui.debtors.DebtTabRow
import com.example.money.domain.model.DebtorFilter
import com.example.money.ui.motion.MoneyLiquidSwitcher
import com.example.money.ui.motion.listEntrance
import com.example.money.ui.motion.rememberListEntrance
import com.example.money.ui.theme.MoneySpacing
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.HapticStrength
import com.example.money.ui.util.vibrate

@Composable
fun TabletHomeLayout(
    nestedScrollConnection: androidx.compose.ui.input.nestedscroll.NestedScrollConnection,
    section: HomeSection,
    onSectionChange: (HomeSection) -> Unit,
    selection: HomeListSelection,
    onSelectionChange: (HomeListSelection) -> Unit,
    syncState: SyncConnectionState,
    snackbarHostState: SnackbarHostState,
    topBar: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    goals: List<SavingsGoal>,
    goalActions: List<com.example.money.domain.model.GoalAction> = emptyList(),
    debtors: List<Debtor>,
    allDebtors: List<Debtor>,
    debtTab: DebtTab,
    onDebtTabChange: (DebtTab) -> Unit,
    debtorFilter: DebtorFilter,
    onDebtorFilterChange: (DebtorFilter) -> Unit,
    debtSearchQuery: String,
    onDebtSearchQueryChange: (String) -> Unit,
    goalMetrics: DashboardGoalMetrics,
    debtMetrics: DashboardDebtMetrics,
    planProgressPercent: Int = 0,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingsGoal) -> Unit,
    onOpenGoal: (SavingsGoal) -> Unit,
    onDeleteGoal: (SavingsGoal) -> Unit,
    onGoalTransfer: (SavingsGoal) -> Unit,
    onLogGoal: (SavingsGoal) -> Unit = {},
    onExpense: (SavingsGoal) -> Unit,
    onRemindDebtor: (Debtor) -> Unit,
    onAddDebtPayment: (Debtor) -> Unit,
    onOpenDebtor: (Debtor) -> Unit = {},
    onAccelerateDebtPayment: (Debtor, Long) -> Unit,
    onMarkDebtPaid: (Debtor) -> Unit = {},
    privacySettings: PrivacySettings = PrivacySettings(),
    autopilotSettings: AutopilotSettings = AutopilotSettings(),
    onOpenAdvisor: () -> Unit = {},
    onApplyAutopilot: () -> Unit = {},
    showCheckIn: Boolean = false,
    onDismissCheckIn: () -> Unit = {},
    onOpenCheckIn: () -> Unit = {},
    onOpenGoalHub: () -> Unit = {},
    onOpenAppLanguage: () -> Unit = {},
    onOpenAppearanceSettings: () -> Unit = {},
    onOpenPrivacySettings: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenAutopilotSettings: () -> Unit = {},
    onOpenCalendarSettings: () -> Unit = {},
    onOpenDebtNotificationSettings: () -> Unit = {},
    onOpenReminders: () -> Unit = onOpenDebtNotificationSettings,
    onOpenBackupSettings: () -> Unit = {},
    onOpenSyncSettings: () -> Unit = {},
    onOpenVoiceSettings: () -> Unit = {},
    onOpenIncomeIdeas: () -> Unit = {},
    onOpenCurrency: () -> Unit = {},
    notes: List<FinanceNote> = emptyList(),
    noteLines: List<FinanceNoteLine> = emptyList(),
    openNoteId: Long? = null,
    onOpenNote: (Long) -> Unit = {},
    onCloseNote: () -> Unit = {},
    onUpdateNote: (FinanceNote) -> Unit = {},
    onSetMark: (FinanceNote, NoteMark) -> Unit = { _, _ -> },
    onSetClosed: (FinanceNote, Boolean) -> Unit = { _, _ -> },
    onDeleteNote: (Long) -> Unit = {},
    onConvertNoteToDebt: (com.example.money.domain.model.FinanceNote, Long) -> Unit = { _, _ -> },
    onAddLine: (Long, String, Long, Long) -> Unit = { _, _, _, _ -> },
    onUpdateLine: (FinanceNoteLine) -> Unit = {},
    onDeleteLine: (Long, Long) -> Unit = { _, _ -> },
    onNoteTitleChange: (FinanceNote, String) -> Unit = { _, _ -> },
    onNoteBodyChange: (FinanceNote, String) -> Unit = { _, _ -> },
    onFlushNoteDraft: (FinanceNote, String, String) -> Unit = { _, _, _ -> },
    noteDraftBlocksRemote: (Long) -> Boolean = { false },
    calendarPermissionGranted: Boolean = true,
    onRequestCalendarPermission: () -> Unit = {},
    onEditDebtor: (Debtor) -> Unit,
    onDeleteDebtor: (Debtor) -> Unit,
    onAddDebt: () -> Unit = {},
    onViewContactHistory: (Debtor) -> Unit = {},
    onShareHistory: (Debtor) -> Unit = {},
    onSyncCalendar: (Debtor) -> Unit = {},
    onRemoveCalendar: (Debtor) -> Unit = {},
    emptyDebtorsTitle: @Composable (DebtorFilter) -> String,
    appMode: AppMode = AppMode.PERSONAL,
    onOpenClients: () -> Unit = {},
    showClients: Boolean = false,
    onToggleClients: () -> Unit = {},
    debtSortMode: com.example.money.domain.model.DebtorSortMode = com.example.money.domain.model.DebtorSortMode.DUE_DATE,
    onDebtSortModeChange: (com.example.money.domain.model.DebtorSortMode) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var goalFilter by remember { mutableStateOf(com.example.money.ui.goal.GoalListFilter.ACTIVE) }
    Scaffold(
        modifier = modifier.nestedScroll(nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = topBar,
        floatingActionButton = floatingActionButton,
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val safeTop = innerPadding.calculateTopPadding()
        val safeBottom = innerPadding.calculateBottomPadding()
        val safeStart = innerPadding.calculateStartPadding(layoutDirection)
        val safeEnd = innerPadding.calculateEndPadding(layoutDirection)
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
                modifier = Modifier.padding(start = safeStart, top = safeTop, bottom = safeBottom),
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                val railColors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                var showSettingsMenu by remember { mutableStateOf(false) }
                SyncStatusIndicator(
                    state = syncState,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                )
                val railContext = LocalContext.current
                listOf(HomeSection.Home, HomeSection.Goals, HomeSection.Debts, HomeSection.Notes).forEach { item ->
                    val selectedItem = section == item
                    NavigationRailItem(
                        selected = selectedItem,
                        onClick = {
                            if (!selectedItem) vibrate(railContext, HapticStrength.MEDIUM)
                            onSectionChange(item)
                            onSelectionChange(HomeListSelection.Overview)
                        },
                        icon = {
                            Icon(
                                imageVector = when (item) {
                                    HomeSection.Home -> if (selectedItem) Icons.Filled.Home else Icons.Outlined.Home
                                    HomeSection.Goals -> if (selectedItem) Icons.Filled.Flag else Icons.Outlined.Flag
                                    HomeSection.Debts -> if (selectedItem) Icons.Filled.People else Icons.Outlined.People
                                    HomeSection.Notes -> if (selectedItem) Icons.Filled.EditNote else Icons.Outlined.EditNote
                                },
                                contentDescription = stringResource(item.titleRes),
                            )
                        },
                        label = { Text(stringResource(item.titleRes)) },
                        colors = railColors,
                    )
                }
                if (appMode == AppMode.PROFESSIONAL) {
                    NavigationRailItem(
                        selected = false,
                        onClick = onOpenClients,
                        icon = {
                            Icon(
                                Icons.Outlined.Work,
                                contentDescription = stringResource(R.string.clients_title),
                            )
                        },
                        label = { Text(stringResource(R.string.clients_title)) },
                        colors = railColors,
                    )
                }
                NavigationRailItem(
                    selected = false,
                    onClick = { showSettingsMenu = true },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings_open),
                        )
                    },
                    label = { Text(stringResource(R.string.nav_more)) },
                    colors = railColors,
                )
                MoneyDropdownMenu(
                    expanded = showSettingsMenu,
                    onDismissRequest = { showSettingsMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.advisor_open)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenAdvisor()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.section_goals)) },
                        onClick = {
                            showSettingsMenu = false
                            onSectionChange(HomeSection.Goals)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.backup_settings_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenBackupSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.income_ideas_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenIncomeIdeas()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.voice_settings_menu)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenVoiceSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.autopilot_settings_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenAutopilotSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.currency_settings_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenCurrency()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.app_language_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenAppLanguage()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.appearance_settings_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenAppearanceSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sync_settings_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenSyncSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.trash_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenTrash()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.privacy_settings_title)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenPrivacySettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.more_reminders)) },
                        onClick = {
                            showSettingsMenu = false
                            onOpenReminders()
                        },
                    )
                }
            }

            if (section == HomeSection.Notes) {
                NotesPage(
                    notes = notes,
                    lines = noteLines,
                    openNoteId = openNoteId,
                    onOpenNote = onOpenNote,
                    onCloseNote = onCloseNote,
                    onUpdateNote = onUpdateNote,
                    onSetMark = onSetMark,
                    onSetClosed = onSetClosed,
                    onDeleteNote = onDeleteNote,
                    onConvertToDebt = onConvertNoteToDebt,
                    onAddLine = onAddLine,
                    onUpdateLine = onUpdateLine,
                    onDeleteLine = onDeleteLine,
                    hideAmounts = privacySettings.hideAmounts,
                    onNoteTitleChange = onNoteTitleChange,
                    onNoteBodyChange = onNoteBodyChange,
                    onFlushNoteDraft = onFlushNoteDraft,
                    noteDraftBlocksRemote = noteDraftBlocksRemote,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = safeTop, bottom = safeBottom, end = safeEnd)
                        .consumeWindowInsets(innerPadding)
                        .imePadding(),
                )
            } else {
            val goalEntrance = rememberListEntrance("tablet-goals")
            val debtEntrance = rememberListEntrance("tablet-debts")
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = safeTop + 8.dp,
                    bottom = safeBottom + 96.dp,
                ),
            ) {
                when (section) {
                    HomeSection.Home -> {
                        item {
                            HomePreviewCards(
                                goalMetrics = goalMetrics,
                                debtMetrics = debtMetrics,
                                hideAmounts = privacySettings.hideAmounts,
                                progressPercent = planProgressPercent,
                                onOwesMeClick = {
                                    onDebtTabChange(DebtTab.OwesMe)
                                    onSectionChange(HomeSection.Debts)
                                },
                                onIOweClick = {
                                    onDebtTabChange(DebtTab.IOwe)
                                    onSectionChange(HomeSection.Debts)
                                },
                                onAccumulatedClick = { onSectionChange(HomeSection.Goals) },
                                onRemainingClick = { onSectionChange(HomeSection.Goals) },
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        homeGoalAndDebtPreview(
                            goals = goals,
                            debtors = allDebtors,
                            hideAmounts = privacySettings.hideAmounts,
                            horizontalPadding = PaddingValues(),
                            onOpenGoals = { onSectionChange(HomeSection.Goals) },
                            onOpenGoal = { goal ->
                                onSectionChange(HomeSection.Goals)
                                onOpenGoal(goal)
                            },
                            onEditGoal = onEditGoal,
                            onDeleteGoal = onDeleteGoal,
                            onGoalTransfer = onGoalTransfer,
                            onExpense = onExpense,
                            onLogGoal = onLogGoal,
                            onOpenDebts = { onSectionChange(HomeSection.Debts) },
                        )
                    }
                    HomeSection.Goals -> {
                        val orderedGoals = com.example.money.ui.goal.filterGoals(
                            GoalProgress.orderedForSection(goals),
                            goalFilter,
                        )
                        item {
                            MoneyLiquidSwitcher(
                                labels = listOf(
                                    stringResource(R.string.goal_filter_active),
                                    stringResource(R.string.goal_filter_completed),
                                ),
                                selectedIndex = if (goalFilter == com.example.money.ui.goal.GoalListFilter.ACTIVE) 0 else 1,
                                onSelected = { index ->
                                    goalFilter = if (index == 0) {
                                        com.example.money.ui.goal.GoalListFilter.ACTIVE
                                    } else {
                                        com.example.money.ui.goal.GoalListFilter.COMPLETED
                                    }
                                },
                            )
                        }
                        if (orderedGoals.isNotEmpty()) {
                            item {
                                GoalsSectionSummary(
                                    goals = orderedGoals,
                                    hideAmounts = privacySettings.hideAmounts,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                        }
                        if (orderedGoals.isEmpty()) {
                            item {
                                MoneyEmptyState(
                                    title = stringResource(
                                        if (goals.isEmpty()) R.string.empty_goals_title else R.string.goal_filter_empty,
                                    ),
                                    hint = stringResource(
                                        if (goals.isEmpty()) R.string.empty_goals_hint else R.string.empty_goals_filter_hint,
                                    ),
                                    icon = Icons.Rounded.Flag,
                                    actionLabel = if (goals.isEmpty()) stringResource(R.string.empty_goals_action) else null,
                                    onAction = if (goals.isEmpty()) onAddGoal else null,
                                )
                            }
                        } else {
                            items(
                                orderedGoals,
                                key = { "tablet-goal-${it.syncId.ifBlank { "id-${it.id}" }}" },
                                contentType = { "goal" },
                            ) { goal ->
                                val pace = goal.dailyGoalCents
                                val daysLeft = goal.deadlineMillis?.let { GoalProgress.daysUntilDeadline(it) }
                                val baseSubtitle = if (goal.kind == GoalKind.ACTION) {
                                    if (goal.actionTotal > 0) {
                                        stringResource(
                                            R.string.goal_action_progress,
                                            goal.actionDone,
                                            goal.actionTotal,
                                        )
                                    } else {
                                        stringResource(R.string.goal_kind_action)
                                    }
                                } else {
                                    stringResource(
                                        R.string.tablet_list_goal_subtitle,
                                        Formatters.currencyFromCents(goal.currentAmountCents, goal.currency, hide = privacySettings.hideAmounts),
                                        Formatters.currencyFromCents(goal.targetAmountCents, goal.currency, hide = privacySettings.hideAmounts),
                                        goal.progressPercent,
                                    )
                                }
                                HomeListCompactRow(
                                    title = goal.name,
                                    subtitle = if (!goal.isCompleted && pace != null && daysLeft != null) {
                                        baseSubtitle + "\n" + stringResource(
                                            R.string.goal_pace_line,
                                            Formatters.currencyFromCents(pace, goal.currency, hide = privacySettings.hideAmounts),
                                            daysLeft,
                                        )
                                    } else {
                                        baseSubtitle
                                    },
                                    selected = selection is HomeListSelection.GoalItem &&
                                        selection.goal.id == goal.id,
                                    onClick = {
                                        onSelectionChange(HomeListSelection.GoalItem(goal))
                                        onOpenGoal(goal)
                                    },
                                    modifier = Modifier
                                        .listEntrance(orderedGoals.indexOf(goal).coerceAtLeast(0), goalEntrance)
                                        .animateItem(
                                            fadeInSpec = MoneyMotion.spec(systemMotionEnabled(LocalContext.current)),
                                            placementSpec = MoneyMotion.springSpec(systemMotionEnabled(LocalContext.current)),
                                            fadeOutSpec = MoneyMotion.spec(systemMotionEnabled(LocalContext.current)),
                                        )
                                        .padding(vertical = 4.dp),
                                )
                            }
                        }
                    }
                    HomeSection.Debts -> {
                        item {
                            DebtTabRow(
                                selectedTab = debtTab,
                                onTabSelected = onDebtTabChange,
                                onOpenCalendar = { onDebtTabChange(DebtTab.Calendar) },
                                onOpenCheckIn = onOpenCheckIn,
                                onApplyAutopilot = if (autopilotSettings.enabled) onApplyAutopilot else null,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                        if (debtTab == DebtTab.Calendar) {
                            item {
                                DebtCalendarTab(
                                    debtors = allDebtors,
                                    hideAmounts = privacySettings.hideAmounts,
                                    calendarPermissionGranted = calendarPermissionGranted,
                                    onOpenCalendarSettings = onOpenCalendarSettings,
                                    onRequestCalendarPermission = onRequestCalendarPermission,
                                    onOpenDebtor = onOpenDebtor,
                                    onAddPayment = onAddDebtPayment,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        } else {
                            if (showCheckIn) {
                                item {
                                    DebtCheckInSheet(
                                        debtors = allDebtors,
                                        hideAmounts = privacySettings.hideAmounts,
                                        onDismiss = onDismissCheckIn,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                }
                            }
                            item {
                                DebtFilterAndSearch(
                                    debtTab = debtTab,
                                    allDebtors = allDebtors,
                                    debtorFilter = debtorFilter,
                                    onDebtorFilterChange = onDebtorFilterChange,
                                    debtSearchQuery = debtSearchQuery,
                                    onDebtSearchQueryChange = onDebtSearchQueryChange,
                                    showClients = showClients && appMode == AppMode.PROFESSIONAL,
                                    onToggleClients = if (appMode == AppMode.PROFESSIONAL) onToggleClients else null,
                                    sortMode = debtSortMode,
                                    onSortModeChange = onDebtSortModeChange,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalInset = 0.dp,
                                )
                            }
                            val clientGroups = if (showClients && appMode == AppMode.PROFESSIONAL) {
                                val type = if (debtTab == DebtTab.OwesMe) com.example.money.domain.model.DebtType.CREDITOR else com.example.money.domain.model.DebtType.DEBTOR
                                val groups = com.example.money.domain.util.ClientIdentity.groups(allDebtors, type, debtSearchQuery)
                                val order = com.example.money.domain.model.DebtorSort.sort(groups.map { it.display }).map { it.id }
                                groups.sortedBy { order.indexOf(it.display.id) }
                            } else {
                                emptyList()
                            }
                            if (showClients && appMode == AppMode.PROFESSIONAL) {
                                if (clientGroups.isEmpty()) {
                                    item {
                                        MoneyEmptyState(
                                            title = stringResource(R.string.clients_empty),
                                            hint = stringResource(R.string.empty_debtors_hint),
                                            icon = Icons.Rounded.People,
                                        )
                                    }
                                } else {
                                    items(
                                        clientGroups,
                                        key = { "tablet-client-${it.open.id}" },
                                        contentType = { "client" },
                                    ) { group ->
                                        HomeListCompactRow(
                                            title = group.display.name,
                                            subtitle = Formatters.currencyFromCents(
                                                group.display.remainingAmountCents,
                                                group.display.currency,
                                                hide = privacySettings.hideAmounts,
                                            ),
                                            selected = selection is HomeListSelection.DebtorItem &&
                                                selection.debtor.id == group.open.id,
                                            onClick = {
                                                onSelectionChange(HomeListSelection.DebtorItem(group.open))
                                                onOpenDebtor(group.open)
                                            },
                                            modifier = Modifier.padding(vertical = 4.dp),
                                        )
                                    }
                                }
                            } else if (debtors.isEmpty()) {
                                item {
                                    MoneyEmptyState(
                                        title = emptyDebtorsTitle(debtorFilter),
                                        hint = stringResource(
                                            if (debtSearchQuery.isNotBlank()) {
                                                R.string.empty_debtors_search_hint
                                            } else {
                                                R.string.empty_debtors_hint
                                            },
                                        ),
                                        icon = Icons.Rounded.People,
                                        actionLabel = if (debtSearchQuery.isBlank()) {
                                            stringResource(R.string.empty_debtors_first_action)
                                        } else {
                                            null
                                        },
                                        onAction = if (debtSearchQuery.isBlank()) onAddDebt else null,
                                    )
                                }
                            } else {
                                items(
                                    debtors,
                                    key = { "tablet-debtor-${it.syncId.ifBlank { "id-${it.id}" }}" },
                                    contentType = { "debtor" },
                                ) { debtor ->
                                    HomeListCompactRow(
                                        title = debtor.name,
                                        subtitle = stringResource(
                                            R.string.tablet_list_debtor_subtitle,
                                            Formatters.currencyFromCents(debtor.remainingAmountCents, debtor.currency, hide = privacySettings.hideAmounts),
                                            Formatters.currencyFromCents(debtor.targetAmountCents, debtor.currency, hide = privacySettings.hideAmounts),
                                        ),
                                        selected = selection is HomeListSelection.DebtorItem &&
                                            selection.debtor.id == debtor.id,
                                        onClick = {
                                            onSelectionChange(HomeListSelection.DebtorItem(debtor))
                                            onOpenDebtor(debtor)
                                        },
                                        modifier = Modifier
                                            .listEntrance(debtors.indexOf(debtor).coerceAtLeast(0), debtEntrance)
                                            .animateItem(
                                                fadeInSpec = MoneyMotion.spec(systemMotionEnabled(LocalContext.current)),
                                                placementSpec = MoneyMotion.springSpec(systemMotionEnabled(LocalContext.current)),
                                                fadeOutSpec = MoneyMotion.spec(systemMotionEnabled(LocalContext.current)),
                                            )
                                            .padding(vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                    HomeSection.Notes -> Unit
                }
            }
            }

            if (section != HomeSection.Notes) {
            Spacer(modifier = Modifier.width(24.dp).fillMaxHeight())

            HomeDetailPane(
                selection = selection,
                goalMetrics = goalMetrics,
                debtMetrics = debtMetrics,
                onEditGoal = onEditGoal,
                onOpenGoal = onOpenGoal,
                onDeleteGoal = onDeleteGoal,
                onGoalTransfer = onGoalTransfer,
                onLogGoal = onLogGoal,
                onExpense = onExpense,
                onRemindDebtor = onRemindDebtor,
                onAddDebtPayment = onAddDebtPayment,
                onOpenDebtor = onOpenDebtor,
                onAccelerateDebtPayment = onAccelerateDebtPayment,
                onMarkDebtPaid = onMarkDebtPaid,
                hideAmounts = privacySettings.hideAmounts,
                progressPercent = planProgressPercent,
                onEditDebtor = onEditDebtor,
                onDeleteDebtor = onDeleteDebtor,
                onViewContactHistory = onViewContactHistory,
                onShareHistory = onShareHistory,
                onSyncCalendar = onSyncCalendar,
                onRemoveCalendar = onRemoveCalendar,
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .padding(top = safeTop, bottom = safeBottom, end = safeEnd)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
            )
            }
        }
    }
}

