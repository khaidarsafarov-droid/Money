package com.example.money.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.BuildConfig
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.data.backup.BackupDeviceState
import com.example.money.settings.AppMode
import com.example.money.ui.components.MoneyTonalCard
import com.example.money.ui.motion.MoneyLiquidSwitcher
import com.example.money.ui.theme.MoneySpacing
import java.text.DateFormat
import java.util.Date

@Composable
internal fun MorePage(
    onOpenBackupSettings: () -> Unit,
    onOpenAppearanceSettings: () -> Unit = {},
    onOpenPrivacySettings: () -> Unit,
    onOpenTrash: () -> Unit = {},
    onOpenReminders: () -> Unit,
    onOpenPremiumSettings: () -> Unit = {},
    onAfterClick: () -> Unit = {},
    appMode: AppMode = AppMode.PERSONAL,
    onAppModeChange: (AppMode) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val backupState by app.backupStateStore.settings.collectAsStateWithLifecycle(BackupDeviceState())
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.lg),
        verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
    ) {
        DrawerGroupLabel(stringResource(R.string.more_group_mode))
        MoneyTonalCard {
            Text(
                text = stringResource(R.string.more_mode_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.more_mode_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.sm, bottom = MoneySpacing.md),
            )
            MoneyLiquidSwitcher(
                labels = listOf(
                    stringResource(R.string.mode_personal),
                    stringResource(R.string.mode_professional),
                ),
                selectedIndex = if (appMode == AppMode.PROFESSIONAL) 1 else 0,
                onSelected = { index ->
                    onAppModeChange(if (index == 1) AppMode.PROFESSIONAL else AppMode.PERSONAL)
                },
            )
        }
        MoneyTonalCard {
            Text(
                text = stringResource(R.string.home_brand),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.more_status_offline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.sm),
            )
            Text(
                text = backupStatusLabel(backupState),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = MoneySpacing.xs),
            )
            Text(
                text = stringResource(R.string.more_app_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.xs),
            )
        }
        com.example.money.ui.premium.PremiumBanner(onClick = onOpenPremiumSettings)
        DrawerGroupLabel(stringResource(R.string.more_group_data_protection))
        MoneyTonalCard {
            SettingsDrawerItem(
                label = stringResource(R.string.more_export_backup),
                icon = Icons.Outlined.SaveAlt,
                onClick = {
                    onOpenBackupSettings()
                    onAfterClick()
                },
            )
            SettingsDrawerItem(
                label = stringResource(R.string.more_reminders),
                icon = Icons.Outlined.Notifications,
                onClick = {
                    onOpenReminders()
                    onAfterClick()
                },
            )
            SettingsDrawerItem(
                label = stringResource(R.string.privacy_settings_title),
                icon = Icons.Outlined.Lock,
                onClick = {
                    onOpenPrivacySettings()
                    onAfterClick()
                },
            )
            SettingsDrawerItem(
                label = stringResource(R.string.appearance_settings_title),
                icon = Icons.Outlined.Palette,
                onClick = {
                    onOpenAppearanceSettings()
                    onAfterClick()
                },
            )
            SettingsDrawerItem(
                label = stringResource(R.string.trash_title),
                icon = Icons.Outlined.Delete,
                onClick = {
                    onOpenTrash()
                    onAfterClick()
                },
            )
        }
    }
}

@Composable
private fun backupStatusLabel(state: BackupDeviceState): String {
    val lastSuccess = state.lastSuccessAtEpochMillis
    return if (lastSuccess == null) {
        stringResource(R.string.more_backup_not_configured)
    } else {
        stringResource(
            R.string.more_backup_last,
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastSuccess)),
        )
    }
}
