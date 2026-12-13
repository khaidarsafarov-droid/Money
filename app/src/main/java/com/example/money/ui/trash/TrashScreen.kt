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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.data.trash.TrashItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as MoneyApplication
    val scope = rememberCoroutineScope()
    var revision by androidx.compose.runtime.remember { mutableIntStateOf(0) }
    val items by produceState(emptyList<TrashItem>(), revision) {
        value = app.trashStore.items()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.trash_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Text(stringResource(R.string.trash_subtitle))
            if (items.isEmpty()) {
                Text(
                    stringResource(R.string.trash_empty),
                    modifier = Modifier.padding(top = 24.dp),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items, key = { "${it.kind}:${it.id}" }) { item ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(item.title, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                scope.launch {
                                    app.trashStore.restore(item)
                                    revision += 1
                                }
                            }) {
                                Text(stringResource(R.string.trash_restore))
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    app.trashStore.purge(item)
                                    revision += 1
                                }
                            }) {
                                Text(stringResource(R.string.trash_purge))
                            }
                        }
                    }
                }
            }
        }
    }
}
