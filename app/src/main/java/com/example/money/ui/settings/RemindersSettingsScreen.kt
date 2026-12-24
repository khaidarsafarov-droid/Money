package com.example.money.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.money.R
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.theme.MoneySpacing

@Composable
fun RemindersSettingsScreen(
    onBack: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MoneyScreenScaffold(
        title = stringResource(R.string.more_reminders),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(MoneySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MoneySpacing.lg),
        ) {
            Text(
                text = stringResource(R.string.debt_notification_settings_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            DebtNotificationSettingsScreen(
                onBack = onBack,
                showTopBar = false,
            )
            Text(
                text = stringResource(R.string.calendar_settings_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            CalendarSettingsScreen(
                onBack = onBack,
                onRequestPermission = onRequestCalendarPermission,
                showTopBar = false,
            )
        }
    }
}
