package com.example.money.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.data.backup.readable.ReadableBackupFormat
import com.example.money.data.locale.AppLanguageManager
import com.example.money.export.ReadableBackupShare
import com.example.money.util.findActivity
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSync: () -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: BackupSettingsViewModel = viewModel(
        factory = BackupSettingsViewModelFactory(app),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingFormat by remember { mutableStateOf<ReadableBackupFormat?>(null) }
    var showDeleteAllLocalDataDialog by remember { mutableStateOf(false) }
    val openPaywall = com.example.money.ui.premium.LocalOpenPaywall.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val createPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReadableBackupFormat.PDF.mimeType),
    ) { uri ->
        val format = pendingFormat
        pendingFormat = null
        if (uri != null && format != null) viewModel.exportToLocalDocument(uri, format)
    }
    val createTxt = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReadableBackupFormat.TXT.mimeType),
    ) { uri ->
        val format = pendingFormat
        pendingFormat = null
        if (uri != null && format != null) viewModel.exportToLocalDocument(uri, format)
    }
    val createXlsx = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReadableBackupFormat.XLSX.mimeType),
    ) { uri ->
        val format = pendingFormat
        pendingFormat = null
        if (uri != null && format != null) viewModel.exportToLocalDocument(uri, format)
    }
    val openDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.previewLocalDocument(uri)
    }

    LaunchedEffect(state.localResetCompleted) {
        if (state.localResetCompleted) {
            AppLanguageManager.applyStored(context)
            context.findActivity()?.recreate() ?: onBack()
        }
    }

    val feedback = state.error?.let { backupErrorMessage(it) }
        ?: state.message?.let { backupMessage(it) }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback)
            viewModel.consumeFeedback()
        }
    }

    state.restorePreview?.let { preview ->
        BackupRestorePreviewDialog(
            preview = preview,
            onDismiss = viewModel::cancelRestore,
            onConfirm = viewModel::confirmRestore,
        )
    }

    if (showDeleteAllLocalDataDialog) {
        DeleteAllLocalDataDialog(
            onDismiss = { showDeleteAllLocalDataDialog = false },
            onConfirm = { confirmation ->
                showDeleteAllLocalDataDialog = false
                viewModel.deleteAllLocalData(confirmation)
            },
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.backup_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_up),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isBusy) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            item {
                BackupSectionCard(
                    title = stringResource(R.string.backup_local_title),
                    body = stringResource(R.string.backup_local_hint),
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                com.example.money.ui.premium.exportBackupGated(
                                    context = context,
                                    isTxt = false,
                                    onPaywall = openPaywall,
                                ) {
                                    pendingFormat = ReadableBackupFormat.PDF
                                    createPdf.launch(
                                        BackupSettingsViewModel.defaultFileName(
                                            ReadableBackupFormat.PDF,
                                            System.currentTimeMillis(),
                                        ),
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy,
                    ) {
                        Text(stringResource(R.string.backup_export_pdf))
                    }
                    OutlinedButton(
                        onClick = {
                            pendingFormat = ReadableBackupFormat.TXT
                            createTxt.launch(
                                BackupSettingsViewModel.defaultFileName(
                                    ReadableBackupFormat.TXT,
                                    System.currentTimeMillis(),
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy,
                    ) {
                        Text(stringResource(R.string.backup_export_txt))
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                com.example.money.ui.premium.exportBackupGated(
                                    context = context,
                                    isTxt = false,
                                    onPaywall = openPaywall,
                                ) {
                                    pendingFormat = ReadableBackupFormat.XLSX
                                    createXlsx.launch(
                                        BackupSettingsViewModel.defaultFileName(
                                            ReadableBackupFormat.XLSX,
                                            System.currentTimeMillis(),
                                        ),
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy,
                    ) {
                        Text(stringResource(R.string.backup_export_xlsx))
                    }
                    state.lastExport?.let { exported ->
                        OutlinedButton(
                            onClick = {
                                ReadableBackupShare.open(
                                    context,
                                    File(exported.cachePath),
                                    exported.format,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isBusy,
                        ) {
                            Text(stringResource(R.string.backup_open_action))
                        }
                        OutlinedButton(
                            onClick = {
                                ReadableBackupShare.share(
                                    context,
                                    File(exported.cachePath),
                                    exported.format,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isBusy,
                        ) {
                            Text(stringResource(R.string.backup_share_action))
                        }
                    }
                }
            }
            item {
                BackupSectionCard(
                    title = stringResource(R.string.backup_restore_title),
                    body = stringResource(R.string.backup_restore_hint),
                ) {
                    Button(
                        onClick = { openDocument.launch(ReadableBackupFormat.importMimeTypes) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy,
                    ) {
                        Text(stringResource(R.string.backup_local_import))
                    }
                }
            }
            item {
                LastBackupCard(state)
            }
            item {
                BackupSectionCard(
                    title = stringResource(R.string.backup_delete_local_title),
                    body = stringResource(R.string.backup_delete_local_hint),
                ) {
                    Button(
                        onClick = { showDeleteAllLocalDataDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(stringResource(R.string.backup_delete_local_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun backupErrorMessage(error: BackupSettingsError): String =
    stringResource(
        when (error) {
            BackupSettingsError.STORAGE -> R.string.backup_error_storage
            BackupSettingsError.INVALID_FILE -> R.string.backup_error_invalid_file
            BackupSettingsError.RESTORE -> R.string.backup_error_restore
            BackupSettingsError.DELETE_CONFIRMATION -> R.string.backup_error_delete_confirmation
            BackupSettingsError.LOCAL_RESET -> R.string.backup_error_local_reset
            BackupSettingsError.UNKNOWN -> R.string.backup_error_unknown
        },
    )

@Composable
private fun backupMessage(message: BackupSettingsMessage): String =
    stringResource(
        when (message) {
            BackupSettingsMessage.LOCAL_EXPORT_COMPLETE -> R.string.backup_message_local_export
            BackupSettingsMessage.RESTORE_COMPLETE -> R.string.backup_message_restore
            BackupSettingsMessage.LOCAL_DATA_DELETED -> R.string.backup_message_local_data_deleted
            BackupSettingsMessage.LOCAL_DATA_DELETED_WITH_WARNINGS ->
                R.string.backup_message_local_data_deleted_with_warnings
        },
    )
