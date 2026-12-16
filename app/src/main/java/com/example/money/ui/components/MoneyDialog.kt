package com.example.money.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.money.R
import com.example.money.ui.theme.MoneySpacing

@Composable
fun MoneyDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissLabel: String = stringResource(R.string.action_cancel),
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        DialogImeEffect()
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            // Robolectric dialog windows report an infinite max height. A finite cap
            // keeps verticalScroll legal there; a real window is already bounded.
            val sheetMax = if (maxHeight == Dp.Infinity) 800.dp else maxHeight
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = MoneySpacing.lg)
                    .heightIn(max = sheetMax),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(MoneySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(
                                minWidth = MoneySpacing.minTouchTarget,
                                minHeight = MoneySpacing.minTouchTarget,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .scrollAboveIme(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
                    ) {
                        content()
                    }

                    if (confirmLabel != null && onConfirm != null) {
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
}
