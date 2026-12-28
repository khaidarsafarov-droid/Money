package com.example.money.ui.premium

import android.content.Context
import com.example.money.MoneyApplication
import com.example.money.domain.model.Debtor
import com.example.money.domain.premium.PaywallSource
import com.example.money.export.DebtHistoryShare
import com.example.money.export.ReconciliationReceipt
import kotlinx.coroutines.flow.first

suspend fun sharePdfHistoryGated(
    context: Context,
    allDebts: List<Debtor>,
    selected: Debtor,
    contactLookupKey: String? = null,
    contactDisplayName: String? = null,
    @Suppress("UNUSED_PARAMETER") onPaywall: (PaywallSource) -> Unit,
) {
    if (contactLookupKey != null && contactDisplayName != null) {
        DebtHistoryShare.shareContactHistory(context, allDebts, contactLookupKey, contactDisplayName)
    } else {
        DebtHistoryShare.sharePersonHistory(context, allDebts, selected)
    }
}

suspend fun shareReceiptGated(
    context: Context,
    debtor: Debtor,
    @Suppress("UNUSED_PARAMETER") onPaywall: (PaywallSource) -> Unit,
) {
    val app = context.applicationContext as MoneyApplication
    val shop = app.preferencesStore.businessDisplayName.first()
    ReconciliationReceipt.share(context, debtor, shop, premium = true)
}

suspend fun exportBackupGated(
    @Suppress("UNUSED_PARAMETER") context: Context,
    @Suppress("UNUSED_PARAMETER") isTxt: Boolean,
    @Suppress("UNUSED_PARAMETER") onPaywall: (PaywallSource) -> Unit,
    onAllowed: () -> Unit,
) {
    onAllowed()
}
