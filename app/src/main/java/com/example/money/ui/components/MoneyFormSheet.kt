package com.example.money.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.motion.MoneyModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.ui.motion.moneySheetMotion
import com.example.money.ui.motion.moneyValidationShake
import com.example.money.ui.theme.MoneyRadius
import com.example.money.ui.theme.MoneySpacing

/**
 * Shared create/edit/payment container. Body scrolls once; callers must not
 * wrap [content] in another vertical scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyFormSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissLabel: String = stringResource(R.string.action_cancel),
    footer: @Composable (ColumnScope.() -> Unit)? = null,
    shakeTrigger: Int = 0,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    MoneyModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = MoneyRadius.xl, topEnd = MoneyRadius.xl),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { BottomSheetDefaults.windowInsets },
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        DialogImeEffect()
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .moneySheetMotion(onDismiss)
                    .moneyValidationShake(shakeTrigger)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = MoneySpacing.lg)
                    .padding(bottom = MoneySpacing.xl),
                verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
                    content = content,
                )
                if (footer != null) {
                    footer()
                } else if (confirmLabel != null && onConfirm != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MoneyButton(
                            text = dismissLabel,
                            onClick = onDismiss,
                            priority = MoneyButtonPriority.Tertiary,
                        )
                        MoneyButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            priority = MoneyButtonPriority.Primary,
                            modifier = Modifier.padding(start = MoneySpacing.sm),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MoneySheetSection(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
