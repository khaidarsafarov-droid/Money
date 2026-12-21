package com.example.money.ui.settings

import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import com.example.money.ui.components.MoneySwitch
import androidx.compose.material3.Text
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.MoneyApplication
import com.example.money.ui.util.withLightHaptic
import com.example.money.R
import com.example.money.ui.components.bringIntoViewOnFocus
import com.example.money.ui.motion.MoneyMediaPreview
import androidx.compose.foundation.clickable
import com.example.money.data.sync.PairingOffer
import com.example.money.data.sync.QrPayloadDecoder
import com.example.money.domain.sync.SyncStatus
import com.example.money.ui.components.SyncStatusIndicator
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncPairingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val enabled by app.preferencesStore.peerSyncEnabled.collectAsStateWithLifecycle(initialValue = false)
    val connection by app.syncService.connectionState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var offer by remember { mutableStateOf<PairingOffer?>(null) }
    var qrImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var peerInput by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val pairedMessage = stringResource(R.string.sync_pair_saved)
    val rejectedMessage = stringResource(R.string.sync_pair_rejected)
    val scanFailedMessage = stringResource(R.string.sync_scan_failed)
    val pasteFailedMessage = stringResource(R.string.sync_paste_failed)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.Default) {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let(QrPayloadDecoder::decode)
                }
            }
            val payload = QrPayloadDecoder.pairingPayload(decoded)
            if (payload == null) {
                message = scanFailedMessage
            } else {
                peerInput = payload
                val accepted = app.syncService.submitPairing(payload)
                message = if (accepted) pairedMessage else rejectedMessage
                if (accepted) app.preferencesStore.setPeerSyncEnabled(true)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.sync_settings_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.sync_settings_title),
                    modifier = Modifier.weight(1f),
                )
                MoneySwitch(
                    checked = enabled,
                    onCheckedChange = withLightHaptic(LocalContext.current) { checked ->
                        scope.launch { app.preferencesStore.setPeerSyncEnabled(checked) }
                    },
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SyncStatusIndicator(connection)
                Text(text = syncStatusLabel(connection.status), style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = {
                    scope.launch {
                        app.preferencesStore.setPeerSyncEnabled(true)
                        val created = app.syncService.issuePairingOffer()
                        val bitmap = withContext(Dispatchers.Default) { qrBitmap(created.qrPayload) }
                        offer = created
                        qrImage = bitmap
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.sync_show_qr))
            }
            offer?.let { current ->
                Text(
                    text = stringResource(R.string.sync_pin_label, current.pin),
                    style = MaterialTheme.typography.headlineSmall,
                )
                qrImage?.let { bitmap ->
                    var previewOpen by remember { mutableStateOf(false) }
                    Image(
                        bitmap = bitmap,
                        contentDescription = stringResource(R.string.sync_qr_content_description),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { previewOpen = true },
                    )
                    if (previewOpen) {
                        MoneyMediaPreview(
                            bitmap = bitmap,
                            contentDescription = stringResource(R.string.sync_qr_content_description),
                            onDismiss = { previewOpen = false },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = peerInput,
                onValueChange = { peerInput = it },
                label = { Text(stringResource(R.string.sync_pair_input_label)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            Button(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.sync_scan_qr))
            }
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                    val payload = QrPayloadDecoder.pairingPayload(pasted) ?: pasted?.trim().orEmpty()
                    if (payload.isBlank()) {
                        message = pasteFailedMessage
                    } else {
                        peerInput = payload
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.sync_paste_code))
            }
            Button(
                onClick = {
                    val raw = peerInput
                    scope.launch {
                        val accepted = app.syncService.submitPairing(raw)
                        message = if (accepted) pairedMessage else rejectedMessage
                        if (accepted) app.preferencesStore.setPeerSyncEnabled(true)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.sync_pair_action))
            }
            message?.let { text ->
                Text(text = text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun syncStatusLabel(status: SyncStatus): String = when (status) {
    SyncStatus.Offline -> stringResource(R.string.sync_status_offline)
    SyncStatus.Discovering -> stringResource(R.string.sync_status_discovering)
    SyncStatus.PeerAvailable -> stringResource(R.string.sync_status_peer_available)
    SyncStatus.Syncing -> stringResource(R.string.sync_status_syncing)
    SyncStatus.Synced -> stringResource(R.string.sync_status_synced)
}

private fun qrBitmap(payload: String): ImageBitmap {
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 256, 256)
    val image = ImageBitmap(matrix.width, matrix.height)
    val canvas = Canvas(image)
    val paint = Paint().apply {
        color = Color.Black
        style = PaintingStyle.Fill
    }
    for (x in 0 until matrix.width) {
        for (y in 0 until matrix.height) {
            if (matrix.get(x, y)) {
                canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, paint)
            }
        }
    }
    return image
}
