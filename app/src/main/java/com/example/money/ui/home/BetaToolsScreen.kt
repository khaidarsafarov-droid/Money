package com.example.money.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.money.R
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.components.MoneyTonalCard
import com.example.money.ui.theme.MoneySpacing

@Composable
fun BetaToolsScreen(
    onBack: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenAdvisor: () -> Unit,
    onOpenIncomeIdeas: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onOpenAutopilotSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MoneyScreenScaffold(
        title = stringResource(R.string.more_beta_tools),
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
                SettingsDrawerItem(
                    label = stringResource(R.string.tab_notes),
                    icon = Icons.Outlined.EditNote,
                    onClick = onOpenNotes,
                )
                SettingsDrawerItem(
                    label = stringResource(R.string.advisor_open),
                    icon = Icons.Outlined.Psychology,
                    onClick = onOpenAdvisor,
                )
                SettingsDrawerItem(
                    label = stringResource(R.string.income_ideas_title),
                    icon = Icons.Outlined.Lightbulb,
                    onClick = onOpenIncomeIdeas,
                )
                SettingsDrawerItem(
                    label = stringResource(R.string.voice_settings_menu),
                    icon = Icons.Outlined.Mic,
                    onClick = onOpenVoiceSettings,
                )
                SettingsDrawerItem(
                    label = stringResource(R.string.autopilot_settings_title),
                    icon = Icons.Outlined.AutoMode,
                    onClick = onOpenAutopilotSettings,
                )
            }
        }
    }
}
