package com.example.money.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.money.ui.theme.moneyAvatarColor
import com.example.money.ui.theme.moneyInitials
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.ui.debtors.DebtDueStatus
import com.example.money.ui.debtors.debtShortStatus
import com.example.money.ui.debtors.debtShortStatusText
import com.example.money.ui.debtors.dueStatus
import com.example.money.ui.motion.debtCardSharedKey
import com.example.money.ui.motion.debtorAvatarSharedKey
import com.example.money.ui.motion.moneySharedBounds
import com.example.money.ui.motion.pressScale
import com.example.money.ui.theme.MoneyRadius
import com.example.money.ui.theme.MoneySpacing
import com.example.money.domain.util.Formatters

@Suppress("UNUSED_PARAMETER")
@Composable
fun DebtorListItem(
    debtor: Debtor,
    onRemind: () -> Unit,
    onAddPayment: () -> Unit,
    onOpen: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAccelerate: (() -> Unit)? = null,
    onCalendar: (() -> Unit)? = null,
    onViewContactHistory: (() -> Unit)? = null,
    onShareHistory: (() -> Unit)? = null,
    onCall: (() -> Unit)? = null,
    onWhatsApp: (() -> Unit)? = null,
    onMarkPaid: (() -> Unit)? = null,
    calendarSynced: Boolean = false,
    hideAmounts: Boolean = false,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val dueStatus = debtor.dueStatus()
    val isOverdue = dueStatus == DebtDueStatus.OVERDUE
    val rowBackground = when {
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val amountLabel = Formatters.currencyFromCents(
        if (debtor.isPaid) debtor.targetAmountCents else debtor.remainingAmountCents,
        debtor.currency,
        hide = hideAmounts,
    )
    val statusText = debtShortStatusText(debtShortStatus(debtor))
    val rowSpoken = listOf(debtor.name, amountLabel, statusText)
        .filter { it.isNotBlank() }
        .joinToString(", ")
    val openLabel = stringResource(R.string.a11y_open)
    val paidActionLabel = stringResource(R.string.a11y_mark_paid)
    val paymentActionLabel = stringResource(R.string.debt_swipe_payment)
    val remindActionLabel = stringResource(R.string.debt_swipe_remind)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .moneySharedBounds(debtCardSharedKey(debtor.id))
                .clip(RoundedCornerShape(MoneyRadius.lg))
                .background(rowBackground)
                .pressScale()
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onOpen)
                .heightIn(min = MoneySpacing.listRow)
                .padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.md)
                .semantics(mergeDescendants = true) {
                    contentDescription = rowSpoken
                    customActions = buildList {
                        if (!debtor.isPaid) {
                            add(
                                CustomAccessibilityAction(paymentActionLabel) {
                                    onAddPayment()
                                    true
                                },
                            )
                        }
                        if (debtor.debtType == DebtType.CREDITOR && !debtor.isPaid) {
                            add(
                                CustomAccessibilityAction(remindActionLabel) {
                                    onRemind()
                                    true
                                },
                            )
                        }
                        if (!debtor.isPaid && onMarkPaid != null) {
                            add(
                                CustomAccessibilityAction(paidActionLabel) {
                                    onMarkPaid()
                                    true
                                },
                            )
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
        ) {
            DebtorAvatar(
                name = debtor.name,
                overdue = isOverdue,
                sharedKey = debtorAvatarSharedKey(debtor.id),
                paid = debtor.isPaid,
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = debtor.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = amountLabel,
                modifier = Modifier.widthIn(max = 140.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun DebtorAvatar(
    name: String,
    overdue: Boolean,
    sharedKey: Any,
    paid: Boolean,
) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .moneySharedBounds(sharedKey)
                .clip(RoundedCornerShape(13.dp))
                .background(moneyAvatarColor(name))
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = moneyInitials(name),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        DebtorAvatarBadge(
            overdue = overdue,
            paid = paid,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}
