package com.example.money.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.LocalMoneyExtraColors

enum class HistoryTransactionKind {
    PAYMENT,
    DEBT,
    DEBT_BORROWED,
    EXPENSE,
    TRANSFER,
    GOAL,
}

@Composable
fun HistoryTransactionRow(
    title: String,
    subtitle: String,
    amount: String?,
    kind: HistoryTransactionKind,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    amountColor: Color? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
) {
    val visual = historyTransactionVisual(kind)
    val resolvedAmountColor = amountColor ?: visual.amountColor
    val spoken = listOfNotNull(title, subtitle, amount).joinToString(", ")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = horizontalPadding, vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(visual.container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = visual.iconTint,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!amount.isNullOrBlank()) {
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = resolvedAmountColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class HistoryTransactionVisual(
    val icon: ImageVector,
    val container: Color,
    val iconTint: Color,
    val amountColor: Color,
)

@Composable
private fun historyTransactionVisual(kind: HistoryTransactionKind): HistoryTransactionVisual {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalMoneyExtraColors.current
    return when (kind) {
        HistoryTransactionKind.PAYMENT, HistoryTransactionKind.TRANSFER -> HistoryTransactionVisual(
            icon = Icons.Rounded.SouthWest,
            container = extra.positiveContainer,
            iconTint = extra.positive,
            amountColor = extra.positive,
        )
        HistoryTransactionKind.DEBT -> HistoryTransactionVisual(
            icon = Icons.Rounded.NorthEast,
            container = extra.warningContainer,
            iconTint = extra.warning,
            amountColor = scheme.onSurface,
        )
        HistoryTransactionKind.DEBT_BORROWED -> HistoryTransactionVisual(
            icon = Icons.Rounded.SouthWest,
            container = extra.negativeContainer,
            iconTint = extra.negative,
            amountColor = scheme.onSurface,
        )
        HistoryTransactionKind.EXPENSE -> HistoryTransactionVisual(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            container = extra.negativeContainer,
            iconTint = extra.negative,
            amountColor = extra.negative,
        )
        HistoryTransactionKind.GOAL -> HistoryTransactionVisual(
            icon = Icons.Rounded.Flag,
            container = scheme.primaryContainer,
            iconTint = scheme.onPrimaryContainer,
            amountColor = scheme.onSurface,
        )
    }
}
