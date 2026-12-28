package com.example.money.ui.premium

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.domain.premium.EntitlementState
import com.example.money.domain.premium.isAdFree
import com.example.money.ui.components.MoneyTonalCard
import com.example.money.ui.theme.MoneySpacing

@Composable
fun PremiumBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as? MoneyApplication
    val entitlement by (app?.container?.entitlementStore?.state?.collectAsStateWithLifecycle(
        initialValue = EntitlementState(),
    ) ?: androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(EntitlementState()) })
    val isAdFree = entitlement.isAdFree(System.currentTimeMillis())

    MoneyTonalCard(modifier = modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(MoneySpacing.xs)) {
            Text(
                text = stringResource(R.string.remove_ads_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (isAdFree) {
                    stringResource(R.string.remove_ads_banner_body_active)
                } else {
                    stringResource(R.string.remove_ads_status_free)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MoneySpacing.sm),
            )
        }
    }
}
