package com.example.money.ui.debtors

import com.example.money.domain.model.DebtorSortMode

import com.example.money.domain.model.DebtorFilter

import com.example.money.domain.model.DebtTab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.example.money.ui.motion.AnimatedAmount
import com.example.money.ui.motion.pressScale
import com.example.money.ui.theme.moneyBalanceBrush
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.example.money.ui.motion.MoneyLiquidSwitcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtDueDateUtils
import com.example.money.ui.theme.MoneyRadius
import com.example.money.ui.theme.MoneySpacing
import com.example.money.domain.util.Formatters

private val directionTabs = listOf(DebtTab.OwesMe, DebtTab.IOwe)

private val listFilters = DebtorFilter.entries

@Suppress("UNUSED_PARAMETER")
@Composable
fun DebtTabRow(
    selectedTab: DebtTab,
    onTabSelected: (DebtTab) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onApplyAutopilot: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MoneyLiquidSwitcher(
            labels = directionTabs.map { stringResource(it.titleRes) },
            selectedIndex = directionTabs.indexOf(selectedTab).coerceAtLeast(0),
            onSelected = { index -> onTabSelected(directionTabs[index]) },
            modifier = Modifier.weight(1f),
        )
        // Check-in and autopilot stay reachable from More / additional tools.
    }
}

@Composable
fun DebtSectionTotal(
    debtors: List<Debtor>,
    tab: DebtTab,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
) {
    if (tab == DebtTab.Calendar) return
    val type = if (tab == DebtTab.OwesMe) DebtType.CREDITOR else DebtType.DEBTOR
    val amountLabel = androidx.compose.runtime.remember(debtors, tab) {
        com.example.money.domain.util.CurrencyTotals.format(
            debtors.filter { it.debtType == type && !it.isPaid }
                .groupBy { it.currency.ifBlank { "USD" } }
                .mapValues { (_, rows) -> rows.sumOf { it.remainingAmountCents } },
        )
    }
    val late = overdueCount(debtors, tab)
    Row(
        modifier = modifier
            .pressScale()
            .fillMaxWidth()
            .clip(RoundedCornerShape(MoneyRadius.lg))
            .background(moneyBalanceBrush())
            .padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MoneySpacing.md),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(tab.titleRes),
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AnimatedAmount(
                text = if (hideAmounts) {
                    Formatters.MASKED_AMOUNT
                } else {
                    amountLabel.ifBlank { Formatters.currencyFromCents(0) }
                },
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
        if (late > 0) {
            Text(
                text = stringResource(R.string.debt_filter_overdue_count, late),
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun overdueCount(debtors: List<Debtor>, tab: DebtTab, now: Long = System.currentTimeMillis()): Int {
    if (tab == DebtTab.Calendar) return 0
    val type = if (tab == DebtTab.OwesMe) DebtType.CREDITOR else DebtType.DEBTOR
    return debtors.count { debtor ->
        debtor.debtType == type &&
            !debtor.isPaid &&
            debtor.dateDue > 0L &&
            DebtDueDateUtils.isOverdue(debtor.dateDue, now)
    }
}

@Composable
fun DebtorFilterRow(
    selectedFilter: DebtorFilter,
    onFilterSelected: (DebtorFilter) -> Unit,
    overdueCount: Int,
    modifier: Modifier = Modifier,
    hideFilters: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    chipHorizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
    ) {
        if (leading != null) {
            leading()
        }
        if (!hideFilters) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = chipHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(listFilters, key = { it.name }) { option ->
                    val label = if (option == DebtorFilter.OVERDUE && overdueCount > 0) {
                        stringResource(R.string.debt_filter_overdue_count, overdueCount)
                    } else {
                        stringResource(option.labelRes)
                    }
                    MoneyFilterChip(
                        selected = selectedFilter == option,
                        onClick = { onFilterSelected(option) },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun DebtFilterAndSearch(
    debtTab: DebtTab,
    allDebtors: List<Debtor>,
    debtorFilter: DebtorFilter,
    onDebtorFilterChange: (DebtorFilter) -> Unit,
    debtSearchQuery: String,
    onDebtSearchQueryChange: (String) -> Unit,
    showClients: Boolean = false,
    onToggleClients: (() -> Unit)? = null,
    openSearch: Boolean = false,
    onSearchOpened: () -> Unit = {},
    sortMode: DebtorSortMode = DebtorSortMode.DUE_DATE,
    onSortModeChange: (DebtorSortMode) -> Unit = {},
    modifier: Modifier = Modifier,
    horizontalInset: androidx.compose.ui.unit.Dp = 16.dp,
) {
    var searchOpen by remember { mutableStateOf(debtSearchQuery.isNotBlank()) }
    val showSearch = searchOpen || debtSearchQuery.isNotBlank()
    androidx.compose.runtime.LaunchedEffect(openSearch) {
        if (openSearch) {
            searchOpen = true
            onSearchOpened()
        }
    }
    BackHandler(enabled = showSearch) {
        searchOpen = false
        if (debtSearchQuery.isNotBlank()) onDebtSearchQueryChange("")
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MoneySpacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
        ) {
            DebtorFilterRow(
                selectedFilter = debtorFilter,
                onFilterSelected = onDebtorFilterChange,
                overdueCount = overdueCount(allDebtors, debtTab),
                hideFilters = showClients,
                leading = onToggleClients?.let { toggle ->
                    {
                        MoneyFilterChip(
                            selected = showClients,
                            onClick = toggle,
                            modifier = Modifier.padding(start = horizontalInset),
                            label = {
                                Text(
                                    text = stringResource(R.string.clients_title),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                },
                modifier = Modifier.weight(1f),
                chipHorizontalPadding = horizontalInset,
            )
            if (showSearch) {
                IconButton(
                    onClick = {
                        searchOpen = false
                        if (debtSearchQuery.isNotBlank()) onDebtSearchQueryChange("")
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.debt_search_hint),
                    )
                }
            }
        }
        androidx.compose.animation.AnimatedVisibility(visible = showSearch) {
            DebtSearchField(
                query = debtSearchQuery,
                onQueryChange = onDebtSearchQueryChange,
                requestFocus = openSearch,
                modifier = Modifier.padding(horizontal = horizontalInset),
            )
        }
    }
}
