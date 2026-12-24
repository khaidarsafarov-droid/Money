package com.example.money.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.example.money.ui.components.MoneySwitch
import androidx.compose.material3.Text
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.ui.util.withLightHaptic
import com.example.money.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarSettingsScreen(
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: CalendarSettingsViewModel = viewModel(
        factory = CalendarSettingsViewModel.Factory(app),
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var hasCalendarPermissions by remember {
        mutableStateOf(app.debtCalendarSyncService.hasPermissions())
    }
    var pendingEnable by remember { mutableStateOf(false) }
    val openPaywall = com.example.money.ui.premium.LocalOpenPaywall.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = app.debtCalendarSyncService.hasPermissions()
                hasCalendarPermissions = granted
                if (granted && pendingEnable) {
                    pendingEnable = false
                    scope.launch {
                        val decision = app.container.premiumFeatureGate.canEnableCalendarAutoSync(true)
                        if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                            openPaywall(decision.source)
                        } else {
                            viewModel.update { it.copy(autoSyncEnabled = true) }
                        }
                    }
                } else if (granted && settings.autoSyncEnabled) {
                    viewModel.syncMissingDebtEvents()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val content: @Composable (Modifier) -> Unit = { contentModifier ->
        Column(
            modifier = contentModifier,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.calendar_settings_title), fontWeight = FontWeight.Bold)
                    Text(
                        text = if (hasCalendarPermissions) {
                            stringResource(R.string.calendar_permission_granted)
                        } else {
                            stringResource(R.string.calendar_permission_denied)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasCalendarPermissions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    SettingSwitch(
                        label = stringResource(R.string.calendar_auto_sync),
                        checked = settings.autoSyncEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasCalendarPermissions) {
                                pendingEnable = true
                                onRequestPermission()
                            } else {
                                pendingEnable = false
                                if (enabled) {
                                    scope.launch {
                                        val decision = app.container.premiumFeatureGate.canEnableCalendarAutoSync(true)
                                        if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                                            openPaywall(decision.source)
                                        } else {
                                            viewModel.update { it.copy(autoSyncEnabled = true) }
                                        }
                                    }
                                } else {
                                    viewModel.update { it.copy(autoSyncEnabled = false) }
                                }
                            }
                        },
                    )
                    SettingSwitch(
                        label = stringResource(R.string.calendar_remind_1d),
                        checked = settings.remindOneDayBefore,
                        enabled = hasCalendarPermissions,
                        onCheckedChange = { checked ->
                            viewModel.update { it.copy(remindOneDayBefore = checked) }
                        },
                    )
                    SettingSwitch(
                        label = stringResource(R.string.calendar_remind_3d),
                        checked = settings.remindThreeDaysBefore,
                        enabled = hasCalendarPermissions,
                        onCheckedChange = { checked ->
                            viewModel.update { it.copy(remindThreeDaysBefore = checked) }
                        },
                    )
                    SettingSwitch(
                        label = stringResource(R.string.calendar_remind_due),
                        checked = settings.remindOnDueDay,
                        enabled = hasCalendarPermissions,
                        onCheckedChange = { checked ->
                            viewModel.update { it.copy(remindOnDueDay = checked) }
                        },
                    )
                    SettingSwitch(
                        label = stringResource(R.string.calendar_use_debts_calendar),
                        checked = settings.useDebtsCalendar,
                        enabled = hasCalendarPermissions,
                        onCheckedChange = { checked ->
                            viewModel.update { it.copy(useDebtsCalendar = checked) }
                        },
                    )
                    if (!hasCalendarPermissions) {
                        Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.calendar_request_permission))
                        }
                    }
                    Button(
                        onClick = viewModel::createDebtsCalendar,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = hasCalendarPermissions,
                    ) {
                        Text(stringResource(R.string.calendar_create_debts_calendar))
                    }
                }
            }
        }
    }
    if (showTopBar) {
        Scaffold(
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                LargeTopAppBar(
                    title = { Text(stringResource(R.string.calendar_settings_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_navigate_up))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            },
        ) { padding ->
            content(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
            )
        }
    } else {
        content(modifier)
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        MoneySwitch(
            checked = checked,
            onCheckedChange = withLightHaptic(LocalContext.current, enabled, onCheckedChange),
            enabled = enabled,
        )
    }
}
