package com.example.money.ui.clients

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.motion.MoneyModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.contacts.ContactResolver
import com.example.money.domain.model.Client
import com.example.money.messaging.ContactInfoResolver
import com.example.money.messaging.SmsPermissions
import com.example.money.settings.CurrencyRegion
import com.example.money.ui.components.DatePickerField
import com.example.money.ui.components.EmptyIllustration
import com.example.money.ui.components.EmptyStateMessage
import com.example.money.ui.components.MoneyButton
import com.example.money.ui.components.DialogImeEffect
import com.example.money.ui.components.MoneyTextField
import com.example.money.ui.components.bringIntoViewOnFocus
import com.example.money.ui.motion.ValidationShakeState
import com.example.money.ui.components.CircleActionButton
import com.example.money.ui.components.QuickPaymentSheet
import com.example.money.ui.home.MoneyAvatar
import com.example.money.ui.debtors.DebtContactActions
import com.example.money.ui.debtors.DebtHistorySheet
import com.example.money.ui.debtors.defaultDueDateMillis
import com.example.money.export.DebtHistoryShare
import com.example.money.ui.util.HapticStrength
import com.example.money.ui.util.vibrate
import com.example.money.ui.util.vibrateShort
import com.example.money.ui.motion.MoneyLiquidSwitcher
import com.example.money.ui.motion.SearchResultMotion
import com.example.money.ui.motion.listEntrance
import com.example.money.ui.motion.moneyValidationShake
import com.example.money.ui.motion.pressScale
import com.example.money.ui.motion.rememberListEntrance
import com.example.money.ui.motion.rememberValidationShake
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic
import com.example.money.ui.util.InputValidators
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientListScreen(
    onBack: () -> Unit,
    onOpenClient: (Long) -> Unit,
    onCreateClient: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: ClientsViewModel = viewModel(
        factory = ClientsViewModel.factory(
            clientRepository = app.clientRepository,
            debtorRepository = app.debtorRepository,
            preferencesStore = app.preferencesStore,
            debtCalendarSyncService = app.debtCalendarSyncService,
        ),
    )
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val sort by viewModel.clientSort.collectAsStateWithLifecycle()
    val currencyRegion by app.preferencesStore.currencyRegion.collectAsStateWithLifecycle(CurrencyRegion.US)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var quickClientId by remember { mutableStateOf<Long?>(null) }
    val clientDebts by (
        quickClientId?.let(viewModel::observeDebts) ?: flowOf(emptyList())
        ).collectAsStateWithLifecycle(emptyList())
    val quickDebt = clientDebts
        .filter { !it.isPaid && it.remainingAmountCents > 0L }
        .maxByOrNull { it.remainingAmountCents }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateClient) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.clients_add))
            }
        },
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.clients_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setSearch,
                label = { Text(stringResource(R.string.clients_search)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            MoneyLiquidSwitcher(
                labels = ClientSort.entries.map { option ->
                    stringResource(
                        when (option) {
                            ClientSort.NAME -> R.string.clients_sort_name
                            ClientSort.DEBT -> R.string.clients_sort_debt
                            ClientSort.LAST_MEETING -> R.string.clients_sort_meeting
                        },
                    )
                },
                selectedIndex = ClientSort.entries.indexOf(sort).coerceAtLeast(0),
                onSelected = { index -> viewModel.setSort(ClientSort.entries[index]) },
            )
            Text(
                text = pluralStringResource(R.plurals.clients_count, clients.size, clients.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
            val entrance = rememberListEntrance("clients")
            SearchResultMotion(searchKey = query to sort, modifier = Modifier.weight(1f)) {
            if (clients.isEmpty()) {
                EmptyStateMessage(
                    title = stringResource(R.string.clients_empty),
                    illustration = EmptyIllustration.Debts,
                    actionLabel = stringResource(R.string.clients_add),
                    onAction = onCreateClient,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(clients, key = { it.id }, contentType = { "client" }) { client ->
                        ClientRow(
                            client = client,
                            currency = currencyRegion,
                            onClick = { onOpenClient(client.id) },
                            onQuickPayment = if (client.debtCents > 0L) {
                                { quickClientId = client.id }
                            } else {
                                null
                            },
                            modifier = Modifier.listEntrance(clients.indexOf(client).coerceAtLeast(0), entrance),
                        )
                    }
                }
            }
            }
        }
    }
    val paymentSavedMessage = stringResource(R.string.msg_payment_saved)
    val undoLabel = stringResource(R.string.action_undo)
    if (quickDebt != null) {
        QuickPaymentSheet(
            remainingCents = quickDebt.remainingAmountCents,
            currencyRegion = currencyRegion,
            onDismiss = { quickClientId = null },
            onSave = { cents ->
                val debtorId = quickDebt.id
                scope.launch {
                    val paymentId = viewModel.recordPayment(debtorId, cents)
                    quickClientId = null
                    if (paymentId != null) {
                        vibrateShort(context)
                        val result = snackbarHostState.showSnackbar(
                            message = paymentSavedMessage,
                            actionLabel = undoLabel,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            vibrate(context, HapticStrength.MEDIUM)
                            viewModel.undoPayment(debtorId, paymentId)
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun ClientRow(
    client: Client,
    currency: CurrencyRegion,
    onClick: () -> Unit,
    onQuickPayment: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale()
            .clickable(onClick = onClick, role = Role.Button),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MoneyAvatar(client.name)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = client.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = Formatters.currencyFromCents(client.debtCents, currency),
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
        )
        if (onQuickPayment != null) {
            TextButton(onClick = onQuickPayment) {
                Text(stringResource(R.string.clients_payment_plus))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientEditorScreen(
    clientId: Long?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: ClientsViewModel = viewModel(
        factory = ClientsViewModel.factory(app.clientRepository, app.debtorRepository),
    )
    val existingFlow = if (clientId == null) flowOf(null) else viewModel.observeClient(clientId)
    val existing by existingFlow.collectAsStateWithLifecycle(initialValue = null)

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phone.orEmpty()) }
    var email by remember(existing?.id) { mutableStateOf(existing?.email.orEmpty()) }
    var company by remember(existing?.id) { mutableStateOf(existing?.company.orEmpty()) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }
    var nameError by remember { mutableStateOf(false) }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) {
            ContactResolver.resolve(context, uri)?.let { contact ->
                if (name.isBlank()) name = contact.displayName
            }
            ContactInfoResolver.resolve(context, uri)?.let { info ->
                if (info.name.isNotBlank() && name.isBlank()) name = info.name
                if (info.phone.isNotBlank()) phone = info.phone
                if (info.email.isNotBlank()) email = info.email
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) contactPicker.launch(null)
    }

    val shake = rememberValidationShake()
    val haptic = rememberMoneyHaptic()
    val saveClient = {
        if (name.isBlank()) {
            nameError = true
            shake.shake()
        } else {
            haptic(MoneyHaptic.Confirm)
            viewModel.save(
                Client(
                    id = existing?.id ?: 0L,
                    syncId = existing?.syncId.orEmpty(),
                    name = name,
                    phone = phone,
                    company = company,
                    email = email.ifBlank { null },
                    lastMeetingAt = existing?.lastMeetingAt,
                    note = note,
                    createdAt = existing?.createdAt ?: 0L,
                ),
            ) { onBack() }
        }
    }
    ClientEditorForm(
        isNew = clientId == null,
        name = name,
        phone = phone,
        email = email,
        company = company,
        note = note,
        nameError = nameError,
        shake = shake,
        onNameChange = {
            name = it
            nameError = false
        },
        onPhoneChange = { phone = it },
        onEmailChange = { email = it },
        onCompanyChange = { company = it },
        onNoteChange = { note = it },
        onPickContact = {
            if (SmsPermissions.canReadContacts(context)) {
                contactPicker.launch(null)
            } else {
                permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        },
        onSave = saveClient,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClientEditorForm(
    isNew: Boolean,
    name: String,
    phone: String,
    email: String,
    company: String,
    note: String,
    nameError: Boolean,
    shake: ValidationShakeState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onCompanyChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onPickContact: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    nameFieldModifier: Modifier = Modifier,
    phoneFieldModifier: Modifier = Modifier,
) {
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val title = stringResource(if (isNew) R.string.clients_add else R.string.clients_edit)
    val back: @Composable () -> Unit = {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
    }
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            if (imeVisible) {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = back,
                )
            } else {
                LargeTopAppBar(
                    title = { Text(title) },
                    navigationIcon = back,
                )
            }
        },
        bottomBar = {
            MoneyButton(
                text = stringResource(R.string.action_save),
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
            )
        },
    ) { padding ->
        // Lift the whole scaffold once. Padding the Save bar and the form
        // separately applied the IME inset twice and collapsed the fields.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.clients_name)) },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text(stringResource(R.string.clients_name_required)) }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(nameFieldModifier)
                    .moneyValidationShake(shake.trigger)
                    .bringIntoViewOnFocus(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = { Text(stringResource(R.string.clients_phone)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next,
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(phoneFieldModifier)
                    .bringIntoViewOnFocus(),
            )
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text(stringResource(R.string.clients_email)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            OutlinedTextField(
                value = company,
                onValueChange = onCompanyChange,
                label = { Text(stringResource(R.string.clients_company)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label = { Text(stringResource(R.string.clients_note)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            TextButton(onClick = onPickContact) {
                Icon(Icons.Outlined.Contacts, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.clients_pick_contact))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreen(
    clientId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDebtWithDueDateSaved: () -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val currency by app.preferencesStore.currencyRegion.collectAsStateWithLifecycle(
        initialValue = CurrencyRegion.US,
    )
    val viewModel: ClientsViewModel = viewModel(
        factory = ClientsViewModel.factory(app.clientRepository, app.debtorRepository),
    )
    val clientLoad by remember(clientId) {
        viewModel.observeClient(clientId).map { ClientLoad(it) }
    }.collectAsStateWithLifecycle(initialValue = null)
    val ready = clientLoad != null
    val client = clientLoad?.client
    val debts by viewModel.observeDebts(clientId).collectAsStateWithLifecycle(initialValue = emptyList())
    var amountText by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var dateDue by remember { mutableLongStateOf(defaultDueDateMillis()) }
    var showAddDebt by remember { mutableStateOf(false) }
    var historyDebtId by remember { mutableStateOf<Long?>(null) }
    var paymentDebt by remember { mutableStateOf<com.example.money.domain.model.Debtor?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val invalidAmount = stringResource(R.string.clients_debt_amount_invalid)
    val historyDebt = debts.firstOrNull { it.id == historyDebtId }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = { Text(client?.name ?: stringResource(R.string.clients_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(onClick = { onEdit(clientId) }) {
                        Text(stringResource(R.string.clients_edit))
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.clients_delete))
                    }
                },
            )
        },
    ) { padding ->
        val current = client
        when {
            !ready -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                }
            }
            current == null -> {
                Text(
                    text = stringResource(R.string.clients_missing),
                    modifier = Modifier.padding(padding).padding(16.dp),
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (current.company.isNotBlank()) {
                                Text(
                                    current.company,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.clients_debt_total,
                                    Formatters.currencyFromCents(current.debtCents, currency),
                                ),
                            )
                            Text(pluralStringResource(R.plurals.client_debts_count, debts.size, debts.size))
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            CircleActionButton(
                                label = stringResource(R.string.debt_action_call),
                                icon = Icons.Outlined.Call,
                                enabled = clientCanCall(current),
                                onClick = { DebtContactActions.dialPhone(context, current.phone) },
                            )
                            CircleActionButton(
                                label = stringResource(R.string.clients_message),
                                icon = Icons.Outlined.Sms,
                                enabled = current.phone.isNotBlank(),
                                onClick = { DebtContactActions.openWhatsApp(context, current.phone, current.name) },
                            )
                            CircleActionButton(
                                label = stringResource(R.string.debt_history_pdf),
                                icon = Icons.Outlined.PictureAsPdf,
                                enabled = debts.isNotEmpty(),
                                onClick = {
                                    debts.firstOrNull()?.let { selected ->
                                        runCatching { DebtHistoryShare.sharePersonHistory(context, debts, selected) }
                                    }
                                },
                            )
                            CircleActionButton(
                                label = stringResource(R.string.add_sheet_payment),
                                icon = Icons.Outlined.Payments,
                                enabled = clientPrimaryPaymentDebt(debts) != null,
                                onClick = { paymentDebt = clientPrimaryPaymentDebt(debts) },
                            )
                        }
                    }
                    item {
                        MoneyButton(
                            text = stringResource(R.string.clients_mark_meeting),
                            onClick = { viewModel.markMeeting(current.id) },
                        )
                    }
                    if (current.lastMeetingAt != null) {
                        item {
                            Text(
                                stringResource(
                                    R.string.clients_last_meeting,
                                    Formatters.date(current.lastMeetingAt),
                                ),
                            )
                        }
                    }
                    items(debts, key = { it.id }) { debt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { historyDebtId = debt.id }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                debt.name,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                Formatters.currencyFromCents(debt.remainingAmountCents, currency),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    item {
                        MoneyButton(
                            text = stringResource(R.string.clients_add_debt),
                            onClick = { showAddDebt = true },
                        )
                    }
                }
            }
        }
    }
    val deletedMessage = stringResource(R.string.clients_deleted)
    val undoLabel = stringResource(R.string.action_undo)
    if (showDelete && client != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.clients_delete_title)) },
            text = { Text(stringResource(R.string.clients_delete_message, client.name)) },
            confirmButton = {
                TextButton(onClick = {
                    val id = client.id
                    showDelete = false
                    viewModel.deleteClient(id)
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(deletedMessage, undoLabel)
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreClient(id)
                        } else {
                            onBack()
                        }
                    }
                }) {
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
    historyDebt?.let { debt ->
        DebtHistorySheet(
            debtor = debt,
            hideAmounts = false,
            allDebtors = debts,
            onDismiss = { historyDebtId = null },
            onAddAdvance = { amount, givenAt, note ->
                scope.launch { app.debtorRepository.addDebtAdvance(debt.id, amount, givenAt, note) }
            },
            onAddPayment = { amount, paidAt ->
                scope.launch { viewModel.recordPayment(debt.id, amount) }
            },
        )
    }
    paymentDebt?.let { debt ->
        QuickPaymentSheet(
            remainingCents = debt.remainingAmountCents,
            currencyRegion = currency,
            onDismiss = { paymentDebt = null },
            onSave = { cents ->
                scope.launch {
                    viewModel.recordPayment(debt.id, cents)
                    paymentDebt = null
                }
            },
        )
    }
    val currentForDebt = client
    if (showAddDebt && currentForDebt != null) {
        MoneyModalBottomSheet(
            onDismissRequest = { showAddDebt = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            contentWindowInsets = { BottomSheetDefaults.windowInsets },
        ) {
            DialogImeEffect()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MoneyTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    label = stringResource(R.string.clients_new_debt_amount),
                    isError = amountError != null,
                    supportingText = amountError,
                )
                DatePickerField(
                    label = stringResource(R.string.field_date),
                    selectedDateMillis = dateDue,
                    onDateSelected = { dateDue = it },
                )
                MoneyButton(
                    text = stringResource(R.string.clients_add_debt),
                    onClick = {
                        val cents = InputValidators.parseAmount(amountText)
                        if (cents == null || cents <= 0L) {
                            amountError = invalidAmount
                        } else {
                            viewModel.addDebt(currentForDebt, cents, currency.currencyCode, dateDue) {
                                amountText = ""
                                dateDue = defaultDueDateMillis()
                                showAddDebt = false
                                onDebtWithDueDateSaved()
                            }
                        }
                    },
                )
            }
        }
    }
}

private data class ClientLoad(val client: Client?)
