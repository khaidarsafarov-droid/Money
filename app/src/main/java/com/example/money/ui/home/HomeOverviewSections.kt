package com.example.money.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material3.Button
import com.example.money.ui.components.MoneyDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.money.R
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.util.HomeDebtStatusEngine
import com.example.money.ui.components.EmptyIllustration
import com.example.money.ui.components.EmptyStateMessage
import com.example.money.domain.model.DebtorSort
import com.example.money.ui.components.DebtorAvatarBadge
import com.example.money.ui.debtors.DebtDueStatus
import com.example.money.ui.debtors.debtShortStatus
import com.example.money.ui.debtors.debtShortStatusText
import com.example.money.ui.debtors.dueStatus
import com.example.money.ui.motion.AnimatedAmount
import com.example.money.ui.motion.MotionGlyph
import com.example.money.ui.motion.MotionGlyphIcon
import com.example.money.ui.motion.goalSharedKey
import com.example.money.ui.motion.moneySharedBounds
import com.example.money.ui.motion.pressScale
import com.example.money.ui.motion.rememberDrawFraction
import com.example.money.ui.theme.LocalMoneyExtraColors
import com.example.money.ui.theme.MoneyRadius
import com.example.money.ui.theme.MoneySpacing
import com.example.money.ui.theme.moneyAvatarColor
import com.example.money.ui.theme.moneyGoalBrush
import com.example.money.ui.theme.moneyInitials
import com.example.money.ui.theme.tabularNumbers
import com.example.money.domain.util.Formatters

fun LazyListScope.homeOverviewSections(
    goals: List<SavingsGoal>,
    debtors: List<Debtor>,
    owedToMeCents: Long,
    iOweCents: Long,
    owedToMeCount: Int,
    iOweCount: Int,
    hideAmounts: Boolean,
    onOwesMe: () -> Unit,
    onIOwe: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenGoal: (SavingsGoal) -> Unit,
    onOpenDebts: () -> Unit,
    onOpenOverdue: () -> Unit,
    onOpenDueSoon: () -> Unit,
    onOpenDebtor: (Debtor) -> Unit,
    onReturned: () -> Unit,
    onAddDebt: () -> Unit,
    onAddGoal: () -> Unit = {},
    onExpense: () -> Unit = {},
    onPhotoCamera: (() -> Unit)?,
    onPhotoGallery: (() -> Unit)?,
    personalMode: Boolean = true,
    onToggleHideAmounts: () -> Unit = {},
    transfers: List<com.example.money.domain.model.Transfer> = emptyList(),
    expenses: List<com.example.money.domain.model.Expense> = emptyList(),
    goalActions: List<com.example.money.domain.model.GoalAction> = emptyList(),
    onOpenAllOperations: (() -> Unit)? = null,
    historyLimit: Int? = 5,
    showNotificationPrompt: Boolean = false,
    onEnableNotifications: () -> Unit = {},
    onDismissNotificationPrompt: () -> Unit = {},
) {
    val overdue = homeOverdueFlags(debtors)
    item {
        HomeDebtPairCards(
            owedToMeCents = owedToMeCents,
            iOweCents = iOweCents,
            hideAmounts = hideAmounts,
            owedToMeOverdue = overdue.owedToMe,
            iOweOverdue = overdue.iOwe,
            onOwesMe = onOwesMe,
            onIOwe = onIOwe,
            onOwesMeOverdue = onOpenOverdue,
            onIOweOverdue = onOpenOverdue,
            modifier = Modifier.padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.xs),
        )
    }
    val nearest = DebtorSort.sort(debtors.filter { !it.isPaid }).take(3)
    val closest = HomeDebtStatusEngine.closestGoal(goals)
    val firstRunEmpty = nearest.isEmpty() && closest == null
    if (firstRunEmpty) {
        item {
            HomeEmptyOnboardingCard(
                onAdd = onAddDebt,
                modifier = Modifier.padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.md),
            )
        }
    } else {
        item {
            HomeSectionTitle(
                title = stringResource(R.string.home_upcoming),
                action = stringResource(R.string.action_see_all),
                onAction = onOpenDebts,
                modifier = Modifier.padding(horizontal = MoneySpacing.lg),
            )
        }
        if (nearest.isEmpty()) {
            item {
                EmptyStateMessage(
                    title = stringResource(R.string.empty_debtors_active),
                    illustration = EmptyIllustration.Debts,
                    modifier = Modifier.padding(horizontal = MoneySpacing.lg),
                )
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = MoneySpacing.lg)
                        .clip(RoundedCornerShape(MoneyRadius.lg))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = MoneySpacing.md),
                ) {
                    nearest.forEach { debtor ->
                        HomeDebtRow(
                            debtor = debtor,
                            hideAmounts = hideAmounts,
                            onClick = { onOpenDebtor(debtor) },
                        )
                    }
                }
            }
        }
    }
    if (showNotificationPrompt) {
        item {
            NotificationPromptLine(
                onEnable = onEnableNotifications,
                onDismiss = onDismissNotificationPrompt,
                modifier = Modifier.padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.sm),
            )
        }
    }
    item {
        HomeQuickActions(
            onReturned = onReturned,
            onAddDebt = onAddDebt,
            onAddGoal = onAddGoal,
            onExpense = onExpense,
            onPhotoCamera = onPhotoCamera,
            onPhotoGallery = onPhotoGallery,
            personalMode = personalMode,
            modifier = Modifier.padding(horizontal = MoneySpacing.sm, vertical = MoneySpacing.sm),
        )
    }
    homeOperationsSection(
        transfers = transfers,
        expenses = expenses,
        goals = goals,
        debtors = debtors,
        goalActions = goalActions,
        hideAmounts = hideAmounts,
        limit = historyLimit,
        onOpenAll = onOpenAllOperations,
        onAdd = onExpense,
    )
    if (closest != null) {
        item {
            HomeSectionTitle(
                title = stringResource(R.string.section_goals),
                action = stringResource(R.string.action_see_all),
                onAction = onOpenGoals,
                modifier = Modifier.padding(horizontal = MoneySpacing.lg),
            )
        }
        item {
            HomeGoalPreview(
                goal = closest,
                hideAmounts = hideAmounts,
                onClick = { onOpenGoal(closest) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MoneySpacing.lg),
            )
        }
    }
    item { Box(modifier = Modifier.height(MoneySpacing.md)) }
}

@Composable
fun HomeDebtPairCards(
    owedToMeCents: Long,
    iOweCents: Long,
    hideAmounts: Boolean,
    owedToMeOverdue: Boolean,
    iOweOverdue: Boolean,
    onOwesMe: () -> Unit,
    onIOwe: () -> Unit,
    onOwesMeOverdue: () -> Unit = onOwesMe,
    onIOweOverdue: () -> Unit = onIOwe,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
    ) {
        HomeDebtMetricCard(
            label = stringResource(R.string.debt_dashboard_owes_me),
            amount = Formatters.currencyFromCents(owedToMeCents, hide = hideAmounts),
            icon = Icons.Rounded.SouthWest,
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            overdue = owedToMeOverdue,
            onClick = if (owedToMeOverdue) onOwesMeOverdue else onOwesMe,
            modifier = Modifier.weight(1f),
        )
        HomeDebtMetricCard(
            label = stringResource(R.string.debt_dashboard_i_owe),
            amount = Formatters.currencyFromCents(iOweCents, hide = hideAmounts),
            icon = Icons.Rounded.NorthEast,
            container = MaterialTheme.colorScheme.errorContainer,
            content = MaterialTheme.colorScheme.onErrorContainer,
            overdue = iOweOverdue,
            onClick = if (iOweOverdue) onIOweOverdue else onIOwe,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeDebtMetricCard(
    label: String,
    amount: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    overdue: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overdueLabel = stringResource(R.string.home_overdue_badge)
    Surface(
        onClick = onClick,
        modifier = modifier
            .pressScale()
            .semantics { contentDescription = if (overdue) "$label $amount, $overdueLabel" else "$label $amount" },
        shape = RoundedCornerShape(24.dp),
        color = container,
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
                Text(text = label, color = content, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                AnimatedAmount(
                    text = amount,
                    color = content,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            if (overdue) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                )
            }
        }
    }
}

@Composable
fun HomeEmptyOnboardingCard(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.home_empty_onboarding),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_empty_add))
            }
        }
    }
}

@Composable
fun HomeBalanceCard(
    owedToMeCents: Long,
    iOweCents: Long,
    hideAmounts: Boolean,
    onOwesMe: () -> Unit,
    onIOwe: () -> Unit,
    onToggleHideAmounts: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.home_balance_label),
    owedToMeCount: Int = 0,
    iOweCount: Int = 0,
    returnedThisMonthCents: Long = 0L,
) {
    HomeDebtPairCards(
        owedToMeCents = owedToMeCents,
        iOweCents = iOweCents,
        hideAmounts = hideAmounts,
        owedToMeOverdue = false,
        iOweOverdue = false,
        onOwesMe = onOwesMe,
        onIOwe = onIOwe,
        modifier = modifier,
    )
}

@Composable
fun HomeStatusStrip(
    overdueCount: Int,
    overdueCents: Long,
    todayCount: Int,
    weekCount: Int,
    hideAmounts: Boolean,
    onOverdue: () -> Unit,
    onDueSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeDebtPairCards(
        owedToMeCents = overdueCents,
        iOweCents = 0L,
        hideAmounts = hideAmounts,
        owedToMeOverdue = overdueCount > 0,
        iOweOverdue = false,
        onOwesMe = onOverdue,
        onIOwe = onDueSoon,
        modifier = modifier,
    )
}

@Composable
private fun NotificationPromptLine(
    onEnable: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MoneyRadius.sm))
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = MoneySpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        TextButton(onClick = onEnable, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.notification_enable_short), maxLines = 1)
        }
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.action_cancel),
            )
        }
    }
}

@Composable
private fun HomeQuickActions(
    onReturned: () -> Unit,
    onAddDebt: () -> Unit,
    onAddGoal: () -> Unit,
    onExpense: () -> Unit,
    onPhotoCamera: (() -> Unit)?,
    onPhotoGallery: (() -> Unit)?,
    personalMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val extra = LocalMoneyExtraColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
    ) {
        QuickAction(
            stringResource(R.string.qa_add_debt),
            Icons.Rounded.Add,
            extra.positiveContainer,
            extra.positive,
            onAddDebt,
            modifier = Modifier.weight(1f),
        )
        QuickAction(
            stringResource(R.string.qa_payment),
            Icons.Rounded.Payments,
            extra.positiveContainer,
            extra.positive,
            onReturned,
            MotionGlyph.Returned,
            modifier = Modifier.weight(1f),
        )
        QuickAction(
            stringResource(R.string.qa_add_goal),
            Icons.Rounded.Flag,
            extra.positiveContainer,
            extra.positive,
            onAddGoal,
            modifier = Modifier.weight(1f),
        )
        if (personalMode) {
            QuickAction(
                stringResource(R.string.qa_expense),
                Icons.AutoMirrored.Rounded.TrendingDown,
                extra.positiveContainer,
                extra.positive,
                onExpense,
                modifier = Modifier.weight(1f),
            )
        } else {
            PhotoAction(onPhotoCamera, onPhotoGallery, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PhotoAction(
    onCamera: (() -> Unit)?,
    onGallery: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val extra = LocalMoneyExtraColors.current
    Box(modifier) {
        QuickAction(
            label = stringResource(R.string.qa_photo),
            icon = Icons.Rounded.PhotoCamera,
            container = extra.positiveContainer,
            tint = extra.positive,
            onClick = {
                when {
                    onCamera != null && onGallery != null -> open = true
                    onCamera != null -> onCamera()
                    onGallery != null -> onGallery()
                }
            },
        )
        MoneyDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (onCamera != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.debt_import_camera)) },
                    onClick = {
                        open = false
                        onCamera()
                    },
                )
            }
            if (onGallery != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.debt_import_gallery)) },
                    onClick = {
                        open = false
                        onGallery()
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    container: Color,
    tint: Color,
    onClick: () -> Unit,
    glyph: MotionGlyph? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .pressScale()
            .semantics { role = Role.Button }
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            if (glyph != null) {
                MotionGlyphIcon(glyph = glyph, tint = tint, play = false, modifier = Modifier.size(22.dp))
            } else {
                Icon(imageVector = icon, contentDescription = label, tint = tint)
            }
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeSectionTitle(
    title: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) {
            Text(
                text = action,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HomeGoalPreview(
    goal: SavingsGoal,
    hideAmounts: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val drawFraction = rememberDrawFraction(goal.progressFraction)
    Column(
        modifier = modifier
            .moneySharedBounds(goalSharedKey(goal.id))
            .pressScale()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(moneyGoalBrush(goal.name.hashCode())),
        )
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(text = goal.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = Formatters.currencyFromCents(goal.currentAmountCents, goal.currency, hide = hideAmounts),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            LinearProgressIndicator(
                progress = drawFraction,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
fun HomeDebtRow(
    debtor: Debtor,
    hideAmounts: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val owedToMe = debtor.debtType == com.example.money.domain.model.DebtType.CREDITOR
    val isOverdue = debtor.dueStatus() == DebtDueStatus.OVERDUE
    val amountColor = when {
        isOverdue -> MaterialTheme.colorScheme.error
        owedToMe -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val amount = Formatters.currencyFromCents(
        debtor.remainingAmountCents,
        debtor.currency,
        hide = hideAmounts,
    )
    val due = subtitle ?: debtShortStatusText(debtShortStatus(debtor))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MoneyAvatar(
            name = debtor.name,
            overdue = isOverdue,
            paid = debtor.isPaid,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = debtor.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (due.isNotBlank()) {
                Text(
                    text = due,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = amount,
            color = amountColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
fun MoneyAvatar(
    name: String,
    sharedKey: Any? = null,
    overdue: Boolean = false,
    paid: Boolean = false,
) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .then(if (sharedKey != null) Modifier.moneySharedBounds(sharedKey) else Modifier)
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(moneyAvatarColor(name)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = moneyInitials(name), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        DebtorAvatarBadge(
            overdue = overdue,
            paid = paid,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}
