package com.example.money.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.money.MoneyApplication
import com.example.money.data.backup.readable.ReadableBackupCodec

class BackupSettingsViewModelFactory(
    private val app: MoneyApplication,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BackupSettingsViewModel::class.java)) {
            val container = app.container
            return BackupSettingsViewModel(
                repository = container.backupRepository,
                documentGateway = container.localBackupDocumentGateway,
                readableBackupCodec = ReadableBackupCodec(app),
                stateStore = container.backupStateStore,
                localDataResetter = container.localDataResetter,
                cacheDir = app.cacheDir,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
