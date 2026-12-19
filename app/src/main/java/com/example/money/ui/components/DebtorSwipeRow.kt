package com.example.money.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.Debtor
import com.example.money.ui.debtors.DebtSwipeEndAction
import com.example.money.ui.debtors.debtSwipeEndAction
import com.example.money.ui.debtors.debtSwipeStartEnabled
import com.example.money.ui.theme.LocalMoneyExtraColors
import com.example.money.ui.theme.MoneyRadius

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtorSwipeRow(
    debtor: Debtor,
    onPayment: () -> Unit,
    onRemind: () -> Unit,
    onSettle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val endAction = debtSwipeEndAction(debtor)
    val startEnabled = debtSwipeStartEnabled(debtor)
    if (!startEnabled && endAction == DebtSwipeEndAction.None) {
        Box(modifier) { content() }
        return
    }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (startEnabled) onPayment()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    when (endAction) {
                        DebtSwipeEndAction.Remind -> onRemind()
                        DebtSwipeEndAction.Settle -> onSettle()
                        DebtSwipeEndAction.None -> Unit
                    }
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = startEnabled,
        enableDismissFromEndToStart = endAction != DebtSwipeEndAction.None,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val extra = LocalMoneyExtraColors.current
            val (container, contentColor, icon, label) = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> SwipeVisual(
                    extra.positive,
                    Color.White,
                    Icons.Outlined.Payments,
                    stringResource(R.string.debt_swipe_payment),
                )
                SwipeToDismissBoxValue.EndToStart -> if (endAction == DebtSwipeEndAction.Remind) {
                    SwipeVisual(
                        MaterialTheme.colorScheme.tertiary,
                        MaterialTheme.colorScheme.onTertiary,
                        Icons.Outlined.Notifications,
                        stringResource(R.string.debt_swipe_remind),
                    )
                } else {
                    SwipeVisual(
                        MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.onError,
                        Icons.Outlined.Check,
                        stringResource(R.string.debt_swipe_settle),
                    )
                }
                SwipeToDismissBoxValue.Settled -> SwipeVisual(
                    Color.Transparent,
                    Color.Transparent,
                    Icons.Outlined.Payments,
                    "",
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(MoneyRadius.lg))
                    .background(container)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                },
            ) {
                if (label.isNotBlank()) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(icon, contentDescription = label, tint = contentColor)
                        Text(
                            text = label,
                            color = contentColor,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        },
        content = { content() },
    )
}

private data class SwipeVisual(
    val container: Color,
    val content: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
)
