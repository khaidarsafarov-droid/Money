package com.example.money.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.money.data.backup.BackupDocumentGateway
import com.example.money.data.backup.BackupProvider
import com.example.money.data.backup.BackupStateStore
import com.example.money.data.backup.LocalDataResetter
import com.example.money.data.backup.readable.ReadableBackupCodec
import com.example.money.data.backup.readable.ReadableBackupFormat
import com.example.money.data.backup.recordBackupError
import com.example.money.data.backup.recordBackupSuccess
import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.repository.BackupRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BackupSettingsViewModel(
    private val repository: BackupRepository,
    private val documentGateway: BackupDocumentGateway,
    private val readableBackupCodec: ReadableBackupCodec,
    private val stateStore: BackupStateStore,
    private val localDataResetter: LocalDataResetter,
    private val cacheDir: File,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
    operationScope: CoroutineScope? = null,
) : ViewModel() {

    private val scope = operationScope ?: viewModelScope
    private val mutableState = MutableStateFlow(BackupSettingsUiState())
    val state: StateFlow<BackupSettingsUiState> = mutableState.asStateFlow()

    private var restoreBundle: BackupBundle? = null

    init {
        scope.launch {
            stateStore.settings.collect { settings ->
                mutableState.update { current -> current.copy(deviceState = settings) }
            }
        }
    }

    fun exportToLocalDocument(uri: Uri, format: ReadableBackupFormat) {
        scope.launch {
            startOperation(BackupSettingsOperation.LOCAL_EXPORT)
            try {
                val bundle = repository.exportBundle()
                val bytes = readableBackupCodec.encode(bundle, format)
                documentGateway.write(uri, bytes)
                val fileName = uri.lastPathSegment
                    ?.substringAfterLast('/')
                    ?.takeIf(String::isNotBlank)
                    ?: defaultFileName(format, currentTimeMillis())
                val cacheFile = File(File(cacheDir, "readable_backups").apply { mkdirs() }, fileName)
                cacheFile.writeBytes(bytes)
                stateStore.recordBackupSuccess(
                    BackupProvider.LOCAL_DOCUMENT,
                    fileName,
                    currentTimeMillis(),
                )
                mutableState.update {
                    it.copy(
                        lastExport = LastExportedBackup(fileName, format, cacheFile.absolutePath),
                        message = BackupSettingsMessage.LOCAL_EXPORT_COMPLETE,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                handleFailure(error)
            } finally {
                finishOperation()
            }
        }
    }

    fun previewLocalDocument(uri: Uri) {
        scope.launch {
            startOperation(BackupSettingsOperation.PREVIEW)
            try {
                val bytes = documentGateway.read(uri)
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "backup"
                val bundle = readableBackupCodec.decode(bytes, fileName)
                restoreBundle = bundle
                mutableState.update {
                    it.copy(
                        restorePreview = BackupRestorePreviewState(
                            fileName = fileName,
                            preview = repository.previewBundle(bundle),
                        ),
                        error = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                handleFailure(error)
            } finally {
                finishOperation()
            }
        }
    }

    fun confirmRestore() {
        scope.launch {
            startOperation(BackupSettingsOperation.RESTORE)
            try {
                val bundle = restoreBundle
                if (bundle == null) {
                    fail(BackupSettingsError.RESTORE)
                    return@launch
                }
                repository.importBundle(bundle)
                restoreBundle = null
                mutableState.update {
                    it.copy(
                        restorePreview = null,
                        message = BackupSettingsMessage.RESTORE_COMPLETE,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                handleFailure(error, fallback = BackupSettingsError.RESTORE)
            } finally {
                finishOperation()
            }
        }
    }

    fun cancelRestore() {
        restoreBundle = null
        mutableState.update { it.copy(restorePreview = null) }
    }

    fun deleteAllLocalData(confirmation: String) {
        if (confirmation != DELETE_CONFIRMATION) {
            fail(BackupSettingsError.DELETE_CONFIRMATION)
            return
        }
        scope.launch {
            startOperation(BackupSettingsOperation.LOCAL_RESET)
            try {
                val result = localDataResetter.reset()
                restoreBundle = null
                mutableState.update {
                    it.copy(
                        restorePreview = null,
                        lastExport = null,
                        localResetCompleted = true,
                        localResetWarnings = result.warnings,
                        message = if (result.warnings.isEmpty()) {
                            BackupSettingsMessage.LOCAL_DATA_DELETED
                        } else {
                            BackupSettingsMessage.LOCAL_DATA_DELETED_WITH_WARNINGS
                        },
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                fail(BackupSettingsError.LOCAL_RESET)
            } finally {
                finishOperation()
            }
        }
    }

    fun consumeFeedback() {
        mutableState.update { it.copy(error = null, message = null) }
    }

    private suspend fun handleFailure(
        error: Exception,
        fallback: BackupSettingsError? = null,
    ) {
        val mapped = fallback ?: mapBackupSettingsFailure(error)
        try {
            stateStore.recordBackupError(
                when (mapped) {
                    BackupSettingsError.STORAGE -> com.example.money.data.backup.BackupErrorCode.STORAGE
                    BackupSettingsError.RESTORE -> com.example.money.data.backup.BackupErrorCode.RESTORE
                    else -> com.example.money.data.backup.BackupErrorCode.UNKNOWN
                },
                currentTimeMillis(),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The typed UI error remains available even if status persistence fails.
        }
        fail(mapped)
    }

    private fun fail(error: BackupSettingsError) {
        mutableState.update { it.copy(error = error, message = null) }
    }

    private fun startOperation(operation: BackupSettingsOperation) {
        mutableState.update { it.copy(operation = operation, error = null, message = null) }
    }

    private fun finishOperation() {
        mutableState.update { it.copy(operation = BackupSettingsOperation.IDLE) }
    }

    companion object {
        const val DELETE_CONFIRMATION = "DELETE"

        fun defaultFileName(format: ReadableBackupFormat, now: Long): String {
            val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
                .format(java.util.Date(now))
            return "finansovyy-kontrol-$stamp.${format.extension}"
        }
    }
}
