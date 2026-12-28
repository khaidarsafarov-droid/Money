package com.example.money.ui.premium

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.data.premium.BillingEvent
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.PaywallSource
import com.example.money.domain.premium.SubscriptionPlan
import com.example.money.domain.premium.isAdFree
import com.example.money.ui.components.MoneyTonalCard
import com.example.money.ui.theme.MoneySpacing
import com.example.money.util.findActivity

@Composable
fun PaywallScreen(
    @Suppress("UNUSED_PARAMETER") source: PaywallSource,
    onClose: () -> Unit,
    onPurchased: () -> Unit = onClose,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val viewModel: PaywallViewModel = viewModel(
        factory = PaywallViewModel.Factory(app.container.billingGateway),
    )
    val products by viewModel.products.collectAsStateWithLifecycle()
    val isLoadingProducts by viewModel.isLoadingProducts.collectAsStateWithLifecycle()
    val entitlement by app.container.entitlementStore.state.collectAsStateWithLifecycle(
        initialValue = EntitlementState(),
    )
    val isAdFree = entitlement.isAdFree(System.currentTimeMillis())
    val liveProduct = products.firstOrNull {
        it.plan == SubscriptionPlan.LIFETIME && it.isLivePrice
    }
    var status by remember { mutableStateOf<BillingEvent>(BillingEvent.Idle) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            status = event
            if (event.isTerminalSuccess()) onPurchased()
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(MoneySpacing.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.remove_ads_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.paywall_close))
                }
            }

            Text(
                text = stringResource(R.string.remove_ads_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.sm),
            )

            Spacer(Modifier.height(MoneySpacing.lg))

            MoneyTonalCard {
                Column(verticalArrangement = Arrangement.spacedBy(MoneySpacing.sm)) {
                    BenefitRow(stringResource(R.string.remove_ads_benefit_no_banners))
                    BenefitRow(stringResource(R.string.remove_ads_benefit_no_interstitials))
                    BenefitRow(stringResource(R.string.remove_ads_benefit_one_time))
                }
            }

            Spacer(Modifier.height(MoneySpacing.lg))

            when {
                isAdFree -> {
                    MoneyTonalCard {
                        Text(
                            text = stringResource(R.string.remove_ads_status_active),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                isLoadingProducts -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = MoneySpacing.md),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.remove_ads_loading_price),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = MoneySpacing.sm),
                        )
                    }
                }
                liveProduct != null -> {
                    Button(
                        onClick = { viewModel.buyRemoveAds(context.findActivity()) },
                        enabled = status !is BillingEvent.Loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (status is BillingEvent.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.remove_ads_buy_with_price, liveProduct.formattedPrice))
                        }
                    }
                }
                else -> {
                    Text(
                        text = stringResource(R.string.remove_ads_price_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = MoneySpacing.sm),
                    )
                    Button(
                        onClick = { viewModel.retryLoadProducts() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.remove_ads_retry))
                    }
                }
            }

            Spacer(Modifier.height(MoneySpacing.sm))

            OutlinedButton(
                onClick = { viewModel.restore() },
                enabled = status !is BillingEvent.Loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.paywall_restore))
            }

            StatusMessage(status)

            Text(
                text = stringResource(R.string.remove_ads_one_time_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.md),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = MoneySpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(MoneySpacing.md),
            ) {
                LegalLink(
                    label = stringResource(R.string.paywall_privacy_policy),
                    url = PRIVACY_POLICY_URL,
                )
                LegalLink(
                    label = stringResource(R.string.paywall_terms_of_use),
                    url = TERMS_OF_USE_URL,
                )
            }
        }
    }
}

private const val PRIVACY_POLICY_URL =
    "https://khaidarsafarov-droid.github.io/Money/privacy-policy.html"
private const val TERMS_OF_USE_URL =
    "https://khaidarsafarov-droid.github.io/Money/terms.html"

@Composable
private fun LegalLink(label: String, url: String) {
    val context = LocalContext.current
    TextButton(
        onClick = {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        },
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun BenefitRow(text: String) {
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun StatusMessage(status: BillingEvent) {
    val msg = when (status) {
        BillingEvent.Pending -> stringResource(R.string.paywall_pending)
        BillingEvent.Canceled -> stringResource(R.string.paywall_canceled)
        is BillingEvent.Error -> stringResource(R.string.paywall_error)
        else -> null
    } ?: return
    Text(
        text = msg,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = MoneySpacing.sm),
    )
}
