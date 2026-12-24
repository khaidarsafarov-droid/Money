package com.example.money.ui.premium

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.premium.AccessDecision
import com.example.money.domain.premium.OfflineFx
import com.example.money.domain.premium.OfflineFxRates
import com.example.money.domain.premium.PaywallSource
import com.example.money.domain.premium.isEffectivelyPremium
import com.example.money.domain.util.Formatters
import com.example.money.ui.theme.MoneySpacing
import kotlinx.coroutines.launch

@Composable
fun MultiCurrencySummary(
    debtors: List<Debtor>,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as? MoneyApplication ?: return
    val usd by app.preferencesStore.usdToTjsRate.collectAsStateWithLifecycle(10.80)
    val rub by app.preferencesStore.rubToTjsRate.collectAsStateWithLifecycle(0.12)
    val entitlement by app.container.entitlementStore.state.collectAsStateWithLifecycle(
        com.example.money.domain.premium.EntitlementState(),
    )
    val openPaywall = LocalOpenPaywall.current
    val scope = rememberCoroutineScope()
    val premium = entitlement.isEffectivelyPremium(System.currentTimeMillis())
    val rates = OfflineFxRates(usdToTjs = usd, rubToTjs = rub)
    val totalTjs = debtors
        .filter { !it.isPaid && it.debtType == DebtType.CREDITOR }
        .sumOf { OfflineFx.toTjs(it.remainingAmountCents, it.currency, rates) }
    Text(
        text = if (premium) {
            stringResource(
                R.string.fx_total_owed,
                Formatters.currencyFromCents(totalTjs, "TJS", hide = hideAmounts),
            )
        } else {
            stringResource(R.string.fx_total_locked)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.xs)
            .clickable {
                if (!premium) {
                    scope.launch {
                        val decision = app.container.premiumFeatureGate.canUseMultiCurrency()
                        if (decision is AccessDecision.RequiresPremium) {
                            openPaywall(PaywallSource.MULTI_CURRENCY)
                        }
                    }
                }
            },
    )
}
