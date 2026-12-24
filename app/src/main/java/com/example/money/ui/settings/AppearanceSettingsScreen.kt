package com.example.money.ui.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.components.MoneySwitch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.settings.AppearanceSettings
import com.example.money.settings.ThemeMode
import com.example.money.settings.dynamicColorAvailable
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.components.MoneyTonalCard
import com.example.money.ui.theme.MoneySpacing
import com.example.money.ui.util.withLightHaptic
import kotlinx.coroutines.launch

@Composable
fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAppLanguage: () -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: AppearanceSettingsViewModel = viewModel(
        factory = AppearanceSettingsViewModel.Factory(app),
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val writeError by viewModel.writeError.collectAsStateWithLifecycle()
    val currencyRegion by app.preferencesStore.currencyRegion.collectAsStateWithLifecycle(
        com.example.money.settings.CurrencyRegion.US,
    )
    var showCurrencyPicker by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AppearanceSettingsContent(
        settings = settings,
        writeError = writeError,
        dynamicColorSupported = dynamicColorAvailable(Build.VERSION.SDK_INT),
        onBack = onBack,
        onThemeMode = { mode -> viewModel.update { it.copy(themeMode = mode) } },
        onDynamicColor = { enabled -> viewModel.update { it.copy(dynamicColor = enabled) } },
        onOpenCurrency = { showCurrencyPicker = true },
        onOpenAppLanguage = onOpenAppLanguage,
        modifier = modifier,
    )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsContent(
    settings: AppearanceSettings,
    writeError: Boolean,
    dynamicColorSupported: Boolean,
    onBack: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onOpenCurrency: () -> Unit = {},
    onOpenAppLanguage: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    MoneyScreenScaffold(
        title = stringResource(R.string.appearance_settings_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(MoneySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
        ) {
            MoneyTonalCard {
                Text(
                    text = stringResource(R.string.appearance_theme_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = MoneySpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        MoneyFilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeMode(mode) },
                            label = {
                                Text(
                                    stringResource(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> R.string.appearance_theme_system
                                            ThemeMode.LIGHT -> R.string.appearance_theme_light
                                            ThemeMode.DARK -> R.string.appearance_theme_dark
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
            }
            MoneyTonalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.appearance_dynamic_color),
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(
                                if (dynamicColorSupported) {
                                    R.string.appearance_dynamic_color_hint
                                } else {
                                    R.string.appearance_dynamic_color_unavailable
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    MoneySwitch(
                        checked = settings.dynamicColor && dynamicColorSupported,
                        onCheckedChange = withLightHaptic(LocalContext.current, onCheckedChange = onDynamicColor),
                        enabled = dynamicColorSupported,
                    )
                }
            }
            MoneyTonalCard {
                Text(
                    text = stringResource(R.string.currency_settings_title),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCurrency)
                        .padding(vertical = MoneySpacing.sm),
                )
                Text(
                    text = stringResource(R.string.app_language_menu),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAppLanguage)
                        .padding(vertical = MoneySpacing.sm),
                )
            }
            Text(
                text = stringResource(R.string.appearance_brand_fallback_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (writeError) {
                Text(
                    text = stringResource(R.string.appearance_write_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
