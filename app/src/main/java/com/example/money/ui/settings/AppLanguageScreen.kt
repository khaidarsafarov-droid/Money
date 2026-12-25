package com.example.money.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.data.locale.AppLanguageManager
import com.example.money.data.locale.AppLanguageStorage
import com.example.money.settings.AppLanguage
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.components.MoneyTonalCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppLanguageScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedLanguage by remember {
        mutableStateOf(AppLanguageStorage.read(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                selectedLanguage = AppLanguageStorage.read(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    MoneyScreenScaffold(
        title = stringResource(R.string.app_language_title),
        modifier = modifier,
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MoneyTonalCard {
                Text(
                    text = stringResource(R.string.app_language_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppLanguage.entries.forEach { language ->
                        MoneyFilterChip(
                            selected = selectedLanguage == language,
                            onClick = {
                                if (selectedLanguage == language) return@MoneyFilterChip
                                selectedLanguage = language
                                AppLanguageManager.persistAndApply(context, language)
                            },
                            label = {
                                Text(
                                    text = when (language) {
                                        AppLanguage.SYSTEM -> stringResource(R.string.app_language_system)
                                        AppLanguage.RU -> stringResource(R.string.app_language_ru)
                                        AppLanguage.EN -> stringResource(R.string.app_language_en)
                                        AppLanguage.TG -> stringResource(R.string.app_language_tg)
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
