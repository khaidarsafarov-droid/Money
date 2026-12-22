package com.example.money.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.settings.OnboardingPreferences
import com.example.money.settings.WelcomePreferences
import com.example.money.ui.settings.CurrencyPickerDialog
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: OnboardingViewModel = viewModel(
        factory = OnboardingViewModel.Factory(app.preferencesStore),
    )
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_STEP_COUNT })
    val scope = rememberCoroutineScope()
    var showCurrencyPicker by remember { mutableStateOf(false) }

    fun finish() {
        OnboardingPreferences.markCompleted(context)
        WelcomePreferences.markWelcomeSeen(context)
        onComplete()
    }

    fun goNext() {
        scope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(ONBOARDING_STEP_COUNT - 1))
        }
    }

    BackHandler(enabled = pagerState.currentPage > 0 && !showCurrencyPicker) {
        scope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                userScrollEnabled = false,
            ) { page ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = RoundedCornerShape(28.dp),
                ) {
                    Column(
                        Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        when (onboardingStepAt(page)) {
                            OnboardingStep.WELCOME -> {
                                Text(
                                    stringResource(R.string.onboarding_welcome_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Button(
                                    onClick = { goNext() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.onboarding_continue))
                                }
                                TextButton(
                                    onClick = { viewModel.skip(::finish) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.onboarding_skip))
                                }
                            }
                            OnboardingStep.CURRENCY -> {
                                Text(
                                    stringResource(R.string.onboarding_welcome_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                TextButton(onClick = { showCurrencyPicker = true }) {
                                    Text(
                                        stringResource(
                                            R.string.onboarding_currency_value,
                                            draft.currency.currencyCode,
                                        ),
                                    )
                                }
                                Button(
                                    onClick = { viewModel.complete(::finish) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.onboarding_start))
                                }
                                TextButton(
                                    onClick = { viewModel.skip(::finish) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.onboarding_skip))
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(ONBOARDING_STEP_COUNT) { index ->
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == index) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                    )
                }
            }
        }
    }
    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selected = draft.currency,
            onDismiss = { showCurrencyPicker = false },
            onSelect = {
                viewModel.updateCurrency(it)
                showCurrencyPicker = false
            },
        )
    }
}
