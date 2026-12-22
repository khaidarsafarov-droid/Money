package com.example.money.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import com.example.money.ui.components.MoneySwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.settings.AutopilotStrategy
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.withLightHaptic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutopilotSettingsScreen(
    onBack: () -> Unit,
    onOpenGoalHub: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: AutopilotSettingsViewModel = viewModel(
        factory = AutopilotSettingsViewModel.Factory(app),
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.autopilot_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_navigate_up))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.autopilot_enabled),
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    MoneySwitch(
                        checked = settings.enabled,
                        onCheckedChange = withLightHaptic(LocalContext.current) { enabled ->
                            viewModel.update { it.copy(enabled = enabled) }
                        },
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.autopilot_daily_amount), fontWeight = FontWeight.SemiBold)
                    var dragCents by remember(settings.dailyAmountCents) {
                        mutableLongStateOf(settings.dailyAmountCents.coerceIn(AUTOPILOT_MIN_CENTS, AUTOPILOT_MAX_CENTS))
                    }
                    Text(
                        Formatters.currencyFromCents(dragCents),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Slider(
                        value = dragCents.toFloat(),
                        onValueChange = { value ->
                            dragCents = ((value / AUTOPILOT_STEP_CENTS).toLong() * AUTOPILOT_STEP_CENTS)
                                .coerceIn(AUTOPILOT_MIN_CENTS, AUTOPILOT_MAX_CENTS)
                        },
                        onValueChangeFinished = {
                            viewModel.update { it.copy(dailyAmountCents = dragCents) }
                        },
                        valueRange = AUTOPILOT_MIN_CENTS.toFloat()..AUTOPILOT_MAX_CENTS.toFloat(),
                        steps = autopilotSliderSteps(AUTOPILOT_MIN_CENTS, AUTOPILOT_MAX_CENTS, AUTOPILOT_STEP_CENTS),
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.autopilot_strategy), fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(
                            R.string.autopilot_strategy_current,
                            stringResource(
                                if (settings.strategy == AutopilotStrategy.AVALANCHE) {
                                    R.string.autopilot_strategy_avalanche
                                } else {
                                    R.string.autopilot_strategy_snowball
                                },
                            ),
                        ),
                    )
                    TextButton(onClick = onOpenGoalHub) {
                        Text(stringResource(R.string.autopilot_strategy_change))
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(
                            R.string.autopilot_round_to_ten,
                            Formatters.currencyFromCents(1_000L),
                        ),
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    MoneySwitch(
                        checked = settings.roundPaymentsToTen,
                        onCheckedChange = withLightHaptic(LocalContext.current) { enabled ->
                            viewModel.update { it.copy(roundPaymentsToTen = enabled) }
                        },
                    )
                }
            }

            val weeklyCheckIn by viewModel.weeklyCheckInSettings.collectAsStateWithLifecycle()
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.weekly_checkin_enabled),
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    MoneySwitch(
                        checked = weeklyCheckIn.enabled,
                        onCheckedChange = withLightHaptic(LocalContext.current) { enabled ->
                            viewModel.updateWeeklyCheckIn { it.copy(enabled = enabled) }
                        },
                    )
                }
            }
        }
    }
}

private const val AUTOPILOT_MIN_CENTS = 100L
private const val AUTOPILOT_MAX_CENTS = 10_000L
private const val AUTOPILOT_STEP_CENTS = 100L

/** Stops between the ends. A 100-cent step across $1..$100 is 98, not 20. */
internal fun autopilotSliderSteps(minCents: Long, maxCents: Long, stepCents: Long): Int {
    if (stepCents <= 0L || maxCents <= minCents) return 0
    return ((maxCents - minCents) / stepCents).toInt() - 1
}
