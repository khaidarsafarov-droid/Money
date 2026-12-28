package com.example.money.ui.premium

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.money.data.premium.BillingProduct
import com.example.money.data.premium.FallbackBillingCatalog
import com.example.money.domain.premium.PaywallSource
import com.example.money.domain.premium.SubscriptionPlan
import com.example.money.ui.theme.MoneySpacing
import com.example.money.util.findActivity

@Composable
fun PaywallScreen(
    source: PaywallSource,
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
    var selected by remember { mutableStateOf(SubscriptionPlan.LIFETIME) }
    var status by remember { mutableStateOf<BillingEvent>(BillingEvent.Idle) }
    val catalog = products.ifEmpty { FallbackBillingCatalog.products() }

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
                    text = stringResource(paywallTitle(source)),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.paywall_close))
                }
            }
            Text(
                text = stringResource(paywallSubtitle(source)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.sm, bottom = MoneySpacing.md),
            )
            listOf(
                R.string.paywall_benefit_clients,
                R.string.paywall_benefit_export,
                R.string.paywall_benefit_regional,
            ).forEach { res ->
                Text(
                    text = "• ${stringResource(res)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(MoneySpacing.md))
            catalog.sortedBy { planOrder(it.plan) }.forEach { product ->
                PlanCard(
                    product = product,
                    selected = selected == product.plan,
                    onClick = { selected = product.plan },
                )
                Spacer(Modifier.height(MoneySpacing.sm))
            }
            when (val event = status) {
                BillingEvent.Loading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = MoneySpacing.sm),
                        horizontalArrangement = Arrangement.Center,
                    ) { CircularProgressIndicator() }
                }
                BillingEvent.Pending -> Text(stringResource(R.string.paywall_pending))
                BillingEvent.Canceled -> Text(stringResource(R.string.paywall_canceled))
                is BillingEvent.Error -> Text(
                    text = stringResource(R.string.paywall_error),
                    color = MaterialTheme.colorScheme.error,
                )
                else -> Unit
            }
            Button(
                onClick = { viewModel.purchase(selected, context.findActivity()) },
                modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.md),
            ) {
                Text(stringResource(R.string.paywall_continue))
            }
            OutlinedButton(
                onClick = viewModel::restore,
                modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
            ) {
                Text(stringResource(R.string.paywall_restore))
            }
            Text(
                text = stringResource(R.string.paywall_auto_renew_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.md),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.xs),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)),
                            )
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.paywall_privacy_policy),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(TERMS_OF_USE_URL)),
                            )
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.paywall_terms_of_use),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

private const val PRIVACY_POLICY_URL =
    "https://github.com/khaidarsafarov-droid/Money/blob/master/docs/PRIVACY_POLICY.md"
private const val TERMS_OF_USE_URL =
    "https://github.com/khaidarsafarov-droid/Money/blob/master/docs/store/privacy_policy.md"

@Composable
private fun PlanCard(
    product: BillingProduct,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(MoneySpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = planLabel(product.plan),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (product.plan == SubscriptionPlan.LIFETIME) {
                Text(
                    text = stringResource(R.string.paywall_best_value),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Text(product.formattedPrice, style = MaterialTheme.typography.bodyLarge)
        if (product.plan == SubscriptionPlan.YEARLY) {
            Text(
                text = stringResource(R.string.paywall_yearly_trial),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun planLabel(plan: SubscriptionPlan): String = stringResource(
    when (plan) {
        SubscriptionPlan.LIFETIME -> R.string.paywall_plan_lifetime
        SubscriptionPlan.YEARLY -> R.string.paywall_plan_yearly
        SubscriptionPlan.MONTHLY -> R.string.paywall_plan_monthly
    },
)

private fun planOrder(plan: SubscriptionPlan): Int = when (plan) {
    SubscriptionPlan.LIFETIME -> 0
    SubscriptionPlan.YEARLY -> 1
    SubscriptionPlan.MONTHLY -> 2
}

private fun paywallTitle(source: PaywallSource): Int = when (source) {
    PaywallSource.BUSINESS_CLIENTS, PaywallSource.BUSINESS_DEBTS -> R.string.paywall_title_clients
    PaywallSource.PDF_XLSX_EXPORT -> R.string.paywall_title_export
    PaywallSource.GOALS -> R.string.paywall_title_goals
    PaywallSource.NOTES -> R.string.paywall_title_notes
    PaywallSource.RECEIPT -> R.string.paywall_title_receipt
    else -> R.string.paywall_title_default
}

private fun paywallSubtitle(source: PaywallSource): Int = when (source) {
    PaywallSource.BUSINESS_CLIENTS, PaywallSource.BUSINESS_DEBTS -> R.string.paywall_subtitle_clients
    PaywallSource.PDF_XLSX_EXPORT -> R.string.paywall_subtitle_export
    PaywallSource.GOALS -> R.string.paywall_subtitle_goals
    PaywallSource.NOTES -> R.string.paywall_subtitle_notes
    PaywallSource.RECEIPT -> R.string.paywall_subtitle_receipt
    else -> R.string.paywall_subtitle_default
}
