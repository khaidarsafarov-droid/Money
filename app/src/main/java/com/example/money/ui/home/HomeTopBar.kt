package com.example.money.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.DebtTab
import com.example.money.settings.AppMode
import com.example.money.ui.components.MoneyDropdownMenu
import com.example.money.ui.components.MoneyTooltipIconButton
import com.example.money.ui.util.rememberMoneyTextHandleHaptic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeTopBar(
    page: HomeTab,
    openNoteId: Long?,
    showWorkClients: Boolean,
    debtTab: DebtTab,
    backTarget: HomeBackTarget,
    onNavigateBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit,
    isTablet: Boolean,
    onOpenSearch: () -> Unit,
    onToggleCalendar: () -> Unit,
    webSocketUrl: String?,
    showTopMenu: Boolean,
    onShowTopMenuChange: (Boolean) -> Unit,
    onSyncUrlCopied: () -> Unit,
    hideGoalsChromeActions: Boolean = false,
    appMode: AppMode = AppMode.PERSONAL,
) {
    val context = LocalContext.current
    val haptic = rememberMoneyTextHandleHaptic()
    val businessMode = appMode == AppMode.PROFESSIONAL
    val title = when {
        openNoteId != null -> stringResource(R.string.tab_notes)
        page == HomeTab.Notes -> stringResource(R.string.tab_notes)
        page == HomeTab.Debts && showWorkClients -> stringResource(R.string.clients_title)
        page == HomeTab.Debts && debtTab == DebtTab.Calendar -> stringResource(R.string.debt_tab_calendar)
        page == HomeTab.Debts && businessMode -> stringResource(R.string.debts_clients_title)
        page == HomeTab.Debts -> stringResource(R.string.tab_debts)
        page == HomeTab.Goals -> stringResource(R.string.section_goals)
        page == HomeTab.More -> stringResource(R.string.nav_more)
        else -> stringResource(R.string.home_brand)
    }
    LargeTopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (businessMode) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.mode_professional),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        },
        navigationIcon = {
            if (homeShowsBackButton(backTarget)) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_navigate_up),
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior,
        actions = {
            if (!hideGoalsChromeActions) {
            MoneyTooltipIconButton(
                tooltip = stringResource(
                    if (hideAmounts) R.string.privacy_toggle_show else R.string.privacy_toggle_hide,
                ),
                icon = if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                onClick = {
                    haptic()
                    onToggleHideAmounts()
                },
            )
            }
            if (!isTablet && !hideGoalsChromeActions) {
                MoneyTooltipIconButton(
                    tooltip = stringResource(R.string.tooltip_search),
                    icon = Icons.Outlined.Search,
                    onClick = onOpenSearch,
                )
                if (page == HomeTab.Debts) {
                    MoneyTooltipIconButton(
                        tooltip = stringResource(R.string.tooltip_calendar),
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = onToggleCalendar,
                    )
                }
            }
            webSocketUrl?.let { url ->
                IconButton(onClick = { onShowTopMenuChange(true) }) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_more_options))
                }
                MoneyDropdownMenu(
                    expanded = showTopMenu,
                    onDismissRequest = { onShowTopMenuChange(false) },
                ) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(stringResource(R.string.sync_web_url_menu))
                                Text(
                                    text = url,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                )
                            }
                        },
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                                as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("sync-url", url))
                            onShowTopMenuChange(false)
                            onSyncUrlCopied()
                        },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}
