package com.example.money.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.data.backup.BackupErrorCode
import java.text.DateFormat
import java.util.Date

@Composable
internal fun LastBackupCard(state: BackupSettingsUiState) {
    val device = state.deviceState
    BackupSectionCard(
        title = stringResource(R.string.backup_status_title),
        body = if (device.lastSuccessAtEpochMillis == null) {
            stringResource(R.string.backup_status_never)
        } else {
            stringResource(
                R.string.backup_status_last_success,
                DateFormat.getDateTimeInstance().format(Date(device.lastSuccessAtEpochMillis)),
                device.lastSuccessFileName.orEmpty(),
            )
        },
    ) {
        if (state.error == null) {
            device.lastError?.let { error ->
                Text(
                    stringResource(R.string.backup_status_error, deviceErrorMessage(error)),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
internal fun BackupSectionCard(
    title: String,
    body: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (body.isNotBlank()) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            content()
        }
    }
}

@Composable
private fun deviceErrorMessage(error: BackupErrorCode): String =
    stringResource(
        when (error) {
            BackupErrorCode.STORAGE -> R.string.backup_error_storage
            BackupErrorCode.RESTORE -> R.string.backup_error_restore
            else -> R.string.backup_error_unknown
        },
    )
