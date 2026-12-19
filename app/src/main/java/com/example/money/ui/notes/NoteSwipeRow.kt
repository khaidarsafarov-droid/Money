package com.example.money.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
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
import com.example.money.domain.model.FinanceNote
import com.example.money.ui.theme.MoneyRadius

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteSwipeRow(
    note: FinanceNote,
    onToggleClosed: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleClosed()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val (container, contentColor, icon, label) = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> SwipeVisual(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary,
                    Icons.Outlined.Check,
                    stringResource(if (note.closed) R.string.note_reopen else R.string.note_close),
                )
                SwipeToDismissBoxValue.EndToStart -> SwipeVisual(
                    MaterialTheme.colorScheme.error,
                    MaterialTheme.colorScheme.onError,
                    Icons.Outlined.Delete,
                    stringResource(R.string.action_delete),
                )
                SwipeToDismissBoxValue.Settled -> SwipeVisual(
                    Color.Transparent,
                    Color.Transparent,
                    Icons.Outlined.Check,
                    "",
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 2.dp)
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
                    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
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
