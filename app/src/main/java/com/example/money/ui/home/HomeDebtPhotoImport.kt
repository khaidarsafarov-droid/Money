package com.example.money.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import com.example.money.R
import com.example.money.domain.model.DebtTab
import com.example.money.domain.model.DebtType
import com.example.money.domain.util.ParsedDebtLine
import com.example.money.ocr.DebtPhotoFiles
import com.example.money.ocr.DebtPhotoOcr
import com.example.money.ui.debtors.DebtPhotoReviewSheet
import com.example.money.ui.debtors.DebtorsViewModel
import com.example.money.ui.motion.LocalMoneyVisibility
import com.example.money.ui.navigation.NotificationPermissionReason
import com.example.money.ui.util.HapticStrength
import com.example.money.ui.util.vibrate
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class HomeDebtPhotoImportController(
    val startCamera: () -> Unit,
    val startGallery: () -> Unit,
    val getLines: () -> List<ParsedDebtLine>?,
    val clearLines: () -> Unit,
    val isBusy: () -> Boolean,
)

@Composable
internal fun rememberHomeDebtPhotoImport(
    scope: CoroutineScope,
): HomeDebtPhotoImportController {
    val context = LocalContext.current
    var photoLines by remember { mutableStateOf<List<ParsedDebtLine>?>(null) }
    var photoBusy by remember { mutableStateOf(false) }
    val cameraFile = remember { mutableStateOf<File?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val file = cameraFile.value
        cameraFile.value = null
        if (!saved || file == null) {
            file?.delete()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            photoBusy = true
            try {
                photoLines = DebtPhotoOcr.recognize(context, listOf(file))
            } finally {
                file.delete()
                photoBusy = false
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(8),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            photoBusy = true
            val files = uris.mapNotNull { DebtPhotoFiles.copyUri(context, it) }
            try {
                photoLines = DebtPhotoOcr.recognize(context, files)
            } finally {
                files.forEach { it.delete() }
                photoBusy = false
            }
        }
    }

    val startDebtCamera: () -> Unit = {
        val file = DebtPhotoFiles.newCapture(context)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraFile.value = file
        cameraLauncher.launch(uri)
    }
    val startDebtGallery: () -> Unit = {
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    return HomeDebtPhotoImportController(
        startCamera = startDebtCamera,
        startGallery = startDebtGallery,
        getLines = { photoLines },
        clearLines = { photoLines = null },
        isBusy = { photoBusy },
    )
}

@Composable
internal fun HomeDebtPhotoReviewHost(
    controller: HomeDebtPhotoImportController,
    scope: CoroutineScope,
    debtorsViewModel: DebtorsViewModel,
    debtTab: DebtTab,
    currencyCode: String,
    showMessage: suspend (String) -> Unit,
    onRequestDueDebtNotification: (NotificationPermissionReason) -> Unit,
) {
    val context = LocalContext.current
    controller.getLines()?.let { lines ->
        val savedMessage = stringResource(R.string.debt_import_saved)
        DebtPhotoReviewSheet(
            lines = lines,
            onDismiss = controller.clearLines,
            onSave = { imported ->
                scope.launch {
                    val type = if (debtTab == DebtTab.IOwe) DebtType.DEBTOR else DebtType.CREDITOR
                    val count = debtorsViewModel.importDebts(
                        imported,
                        currencyCode,
                        type,
                    )
                    controller.clearLines()
                    if (count > 0) {
                        vibrate(context, HapticStrength.MEDIUM)
                        showMessage(savedMessage)
                        if (imported.any { it.dateDue > 0L }) {
                            onRequestDueDebtNotification(NotificationPermissionReason.FIRST_DUE_DEBT)
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun HomeDebtPhotoOverlays(
    showDebtAddMenu: Boolean,
    onDismissDebtAddMenu: () -> Unit,
    onManualAdd: () -> Unit,
    controller: HomeDebtPhotoImportController,
) {
    AnimatedVisibility(visible = showDebtAddMenu) {
        CompositionLocalProvider(LocalMoneyVisibility provides this) {
            DebtAddMenuSheet(
                onDismiss = onDismissDebtAddMenu,
                onManual = onManualAdd,
                onCamera = controller.startCamera,
                onGallery = controller.startGallery,
            )
        }
    }
    if (controller.isBusy()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    }
}
