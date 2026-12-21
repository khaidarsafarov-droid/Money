package com.example.money.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.components.MoneySwitch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.components.MoneyTonalCard
import com.example.money.ui.util.withLightHaptic

@Composable
fun PrivacySettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: PrivacySettingsViewModel = viewModel(
        factory = PrivacySettingsViewModel.Factory(app),
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val writeError by viewModel.writeError.collectAsStateWithLifecycle()

    MoneyScreenScaffold(
        title = stringResource(R.string.privacy_settings_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrivacyToggleCard(
                title = stringResource(R.string.privacy_hide_amounts),
                checked = settings.hideAmounts,
                onCheckedChange = { checked -> viewModel.update { it.copy(hideAmounts = checked) } },
            )
            PrivacyToggleCard(
                title = stringResource(R.string.privacy_hide_widget),
                checked = settings.hideOnWidget,
                onCheckedChange = { checked -> viewModel.update { it.copy(hideOnWidget = checked) } },
            )
            Text(
                text = stringResource(R.string.privacy_mask_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (writeError) {
                Text(
                    text = stringResource(R.string.privacy_write_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                text = stringResource(R.string.privacy_data_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(stringResource(R.string.privacy_data_local))
            Text(stringResource(R.string.privacy_data_sync))
        }
    }
}

@Composable
private fun PrivacyToggleCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    MoneyTonalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold,
            )
            MoneySwitch(
                checked = checked,
                onCheckedChange = withLightHaptic(LocalContext.current, onCheckedChange = onCheckedChange),
            )
        }
    }
}
