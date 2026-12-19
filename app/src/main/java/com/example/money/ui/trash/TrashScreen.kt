package com.example.money.ui.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.money.data.trash.TrashStore
import com.example.money.ui.theme.MoneySpacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as MoneyApplication
    val scope = rememberCoroutineScope()
    val items by app.trashStore.observe().collectAsStateWithLifecycle(emptyList())
    var pendingPurge by remember { mutableStateOf<TrashItem?>(null) }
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
            if (items.isEmpty()) {
                Text(
                    text = stringResource(R.string.trash_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = MoneySpacing.lg),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(MoneySpacing.md)) {
                    items(items, key = { "${it.kind}:${it.id}" }) { item ->
                        Row(
                            modifier = Modifier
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
    pendingPurge?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingPurge = null },
            title = { Text(stringResource(R.string.trash_purge_title)) },
            text = { Text(stringResource(R.string.trash_purge_body, item.title)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingPurge = null
                    scope.launch { app.trashStore.purge(item) }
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
}
