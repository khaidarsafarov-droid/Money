package com.example.money.ui.settings

import com.example.money.data.backup.BackupDeviceState
import com.example.money.data.backup.LocalDataResetWarning
import com.example.money.data.backup.readable.ReadableBackupFormat
import com.example.money.domain.backup.BackupFormatException
import com.example.money.domain.backup.BackupPreview
import com.example.money.domain.backup.BackupStorageException

enum class BackupSettingsOperation {
    IDLE,
    LOCAL_EXPORT,
    PREVIEW,
    RESTORE,
    LOCAL_RESET,
}

enum class BackupSettingsError {
    STORAGE,
    INVALID_FILE,
    RESTORE,
    DELETE_CONFIRMATION,
    LOCAL_RESET,
    UNKNOWN,
}

enum class BackupSettingsMessage {
    LOCAL_EXPORT_COMPLETE,
    RESTORE_COMPLETE,
    LOCAL_DATA_DELETED,
    LOCAL_DATA_DELETED_WITH_WARNINGS,
}

data class BackupRestorePreviewState(
    val fileName: String,
    val preview: BackupPreview,
)

data class LastExportedBackup(
    val fileName: String,
    val format: ReadableBackupFormat,
    val cachePath: String,
)

data class BackupSettingsUiState(
    val deviceState: BackupDeviceState = BackupDeviceState(),
    val operation: BackupSettingsOperation = BackupSettingsOperation.IDLE,
    val restorePreview: BackupRestorePreviewState? = null,
    val lastExport: LastExportedBackup? = null,
    val error: BackupSettingsError? = null,
    val message: BackupSettingsMessage? = null,
    val localResetCompleted: Boolean = false,
    val localResetWarnings: List<LocalDataResetWarning> = emptyList(),
) {
    val isBusy: Boolean
        get() = operation != BackupSettingsOperation.IDLE
}

internal fun mapBackupSettingsFailure(error: Exception): BackupSettingsError =
    when (error) {
        is BackupFormatException -> BackupSettingsError.INVALID_FILE
        is BackupStorageException -> BackupSettingsError.STORAGE
        else -> BackupSettingsError.UNKNOWN
    }
