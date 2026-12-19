package com.example.money.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.util.GoalProgress
import com.example.money.ui.motion.goalSharedKey
import com.example.money.ui.motion.moneySharedBounds
import com.example.money.ui.motion.pressScale
import com.example.money.ui.motion.rememberDrawFraction
import com.example.money.ui.theme.MoneySpacing
import com.example.money.ui.theme.moneyCaptionStyle
import com.example.money.ui.util.Formatters

@Composable
fun GoalListItem(
    goal: SavingsGoal,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit = {},
    onTransfer: (() -> Unit)? = null,
    onExpense: (() -> Unit)? = null,
    onLog: (() -> Unit)? = null,
    hideAmounts: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isMoney = goal.kind == GoalKind.MONEY
    val contribute = onLog ?: if (isMoney) onTransfer else null
    val barFraction = if (isMoney) goal.progressFraction else goal.actionProgressFraction
    val drawFraction = rememberDrawFraction(barFraction)
    val barPercent = if (isMoney) goal.progressPercent else goal.actionProgressPercent
    val isDeadlinePassed = goal.deadlineMillis != null &&
        GoalProgress.isDeadlinePassed(goal.deadlineMillis) &&
        !goal.isCompleted
    val progressColor = when {
        goal.isOverAchieved -> MaterialTheme.colorScheme.primary
        goal.isCompleted -> MaterialTheme.colorScheme.primary
        isDeadlinePassed -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        onClick = onOpen,
        modifier = modifier
            .moneySharedBounds(goalSharedKey(goal.id))
            .pressScale()
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MoneySpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = goal.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                GoalStatusBadge(
                    label = when {
                        goal.isCompleted -> stringResource(R.string.goal_status_completed)
                        isDeadlinePassed -> stringResource(R.string.goal_deadline_passed_short)
                        else -> stringResource(R.string.goal_status_active)
                    },
                    isCompleted = goal.isCompleted,
                    isOverdue = isDeadlinePassed,
                )
            }

            Text(
                text = if (isMoney) {
                    Formatters.currencyFromCents(goal.currentAmountCents, hide = hideAmounts) +
                        " / " +
                        Formatters.currencyFromCents(goal.targetAmountCents, hide = hideAmounts)
                } else if (goal.actionTotal > 0) {
                    stringResource(R.string.goal_action_progress, goal.actionDone, goal.actionTotal)
                } else {
                    stringResource(R.string.goal_kind_action)
                },
                style = moneyCaptionStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!hideAmounts) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MoneySpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LinearProgressIndicator(
                        progress = drawFraction,
                        modifier = Modifier.weight(1f),
                        color = progressColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Text(
                        text = "$barPercent%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = progressColor,
                    )
                }
            }

            if (!goal.isCompleted && contribute != null) {
                MoneyButton(
                    text = stringResource(R.string.goal_contribute),
                    onClick = contribute,
                    priority = MoneyButtonPriority.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
