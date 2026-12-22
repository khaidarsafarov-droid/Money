package com.example.money.ui.home

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.example.money.ui.components.MoneyExtendedFab

@Composable
internal fun HomeFab(
    isTablet: Boolean,
    tabletSection: HomeSection,
    selectedTab: Int,
    listState: LazyListState,
    importFromPhoto: Boolean,
    onAddDebtMenu: () -> Unit,
    onAddDebtManual: () -> Unit,
    onAddGoal: () -> Unit,
    onAddNote: () -> Unit,
    onAddAnything: (PagePlusAction) -> Unit,
) {
    val pagePlus = if (isTablet) {
        plusActionFor(tabletSection)
    } else {
        plusActionFor(HomeTab.entries[selectedTab])
    }
    val showFab = if (isTablet) {
        true
    } else {
        showsPageFab(HomeTab.entries.getOrElse(selectedTab) { HomeTab.Home }, tablet = false)
    }
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }
    if (showFab) {
        MoneyExtendedFab(
            text = stringResource(plusContentRes(pagePlus)),
            icon = Icons.Default.Add,
            expanded = fabExpanded,
            onClick = {
                when (pagePlus) {
                    PagePlusAction.AddDebt -> if (importFromPhoto) onAddDebtMenu() else onAddDebtManual()
                    PagePlusAction.AddGoal -> onAddGoal()
                    PagePlusAction.AddNote -> onAddNote()
                    PagePlusAction.AddAnything -> onAddAnything(pagePlus)
                }
            },
        )
    }
}
