package com.example.money.ui.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.data.trash.TrashItem
import com.example.money.staged.StagedDeleteKind
import com.example.money.data.trash.TrashStore
import com.example.money.ui.motion.MoneyLiquidSwitcher
import com.example.money.ui.motion.SearchResultMotion
import com.example.money.ui.motion.listEntrance
import com.example.money.ui.motion.rememberListEntrance
import com.example.money.ui.theme.MoneySpacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as MoneyApplication
    val scope = rememberCoroutineScope()
    val items by app.trashStore.observe().collectAsStateWithLifecycle(emptyList())
    var pendingPurge by remember { mutableStateOf<TrashItem?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(TrashFilter.ALL) }
    val visible = filterTrash(items, filter)
    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.trash_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (items.isNotEmpty()) {
                        TextButton(onClick = { confirmEmpty = true }) {
                            Text(stringResource(R.string.trash_empty_action))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.md),
            verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
        ) {
            Text(
                text = stringResource(R.string.trash_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MoneyLiquidSwitcher(
                labels = TrashFilter.entries.map { option ->
                    stringResource(
                        when (option) {
                            TrashFilter.ALL -> R.string.trash_filter_all
                            TrashFilter.DEBTS -> R.string.trash_filter_debts
                            TrashFilter.GOALS -> R.string.trash_filter_goals
                        },
                    )
                },
                selectedIndex = TrashFilter.entries.indexOf(filter).coerceAtLeast(0),
                onSelected = { index -> filter = TrashFilter.entries[index] },
            )
            val entrance = rememberListEntrance("trash")
            SearchResultMotion(searchKey = filter) {
            if (visible.isEmpty()) {
                Text(
                    text = stringResource(R.string.trash_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = MoneySpacing.lg),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(MoneySpacing.md)) {
                    items(visible, key = { "${it.kind}:${it.id}" }) { item ->
                        Row(
                            modifier = Modifier
                                .listEntrance(visible.indexOf(item).coerceAtLeast(0), entrance)
                                .fillMaxWidth()
                                .padding(vertical = MoneySpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.trash_days_left,
                                        TrashStore.daysRemaining(item.deletedAtUtc),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = {
                                scope.launch { app.trashStore.restore(item) }
                            }) {
                                Text(stringResource(R.string.trash_restore))
                            }
                            TextButton(onClick = { pendingPurge = item }) {
                                Text(stringResource(R.string.trash_purge))
                            }
                        }
                    }
                }
            }
            }
        }
    }
    pendingPurge?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingPurge = null },
            title = { Text(stringResource(R.string.trash_purge_title)) },
            text = { Text(stringResource(R.string.trash_purge_body, item.title)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingPurge = null
                    scope.launch {
                        if (item.kind == StagedDeleteKind.DEBT) {
                            app.debtReminderScheduler.cancel(item.id)
                        }
                        app.trashStore.purge(item)
                    }
                }) {
                    Text(stringResource(R.string.trash_purge))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPurge = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text(stringResource(R.string.trash_empty_title)) },
            text = { Text(stringResource(R.string.trash_empty_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmEmpty = false
                    scope.launch {
                        items.filter { it.kind == StagedDeleteKind.DEBT }.forEach {
                            app.debtReminderScheduler.cancel(it.id)
                        }
                        app.trashStore.purgeAll()
                    }
                }) {
                    Text(stringResource(R.string.trash_empty_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
