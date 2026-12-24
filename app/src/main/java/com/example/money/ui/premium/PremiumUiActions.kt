package com.example.money.ui.premium

import android.content.Context
import com.example.money.MoneyApplication
import com.example.money.domain.model.Debtor
import com.example.money.domain.premium.AccessDecision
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
    onPaywall: (PaywallSource) -> Unit,
) {
    val app = context.applicationContext as MoneyApplication
    val store = app.container.entitlementStore
    val gate = app.container.premiumFeatureGate
    val used = store.current().freePdfXlsxExportsUsed
    when (val decision = gate.canExportPdfOrXlsx(used)) {
        is AccessDecision.RequiresPremium -> onPaywall(decision.source)
        AccessDecision.Allowed -> {
            if (!gate.isPremium()) store.incrementPdfXlsxExports()
            if (contactLookupKey != null && contactDisplayName != null) {
                DebtHistoryShare.shareContactHistory(context, allDebts, contactLookupKey, contactDisplayName)
            } else {
                DebtHistoryShare.sharePersonHistory(context, allDebts, selected)
            }
        }
    }
}

suspend fun shareReceiptGated(
    context: Context,
    debtor: Debtor,
    onPaywall: (PaywallSource) -> Unit,
) {
    val app = context.applicationContext as MoneyApplication
    val store = app.container.entitlementStore
    val gate = app.container.premiumFeatureGate
    val used = store.current().freeReceiptsUsed
    when (val decision = gate.canShareReceipt(used)) {
        is AccessDecision.RequiresPremium -> onPaywall(decision.source)
        AccessDecision.Allowed -> {
            val premium = gate.isPremium()
            if (!premium) store.incrementReceipts()
            val shop = if (premium) app.preferencesStore.businessDisplayName.first() else null
            ReconciliationReceipt.share(context, debtor, shop, premium)
        }
    }
}

suspend fun exportBackupGated(
    context: Context,
    isTxt: Boolean,
    onPaywall: (PaywallSource) -> Unit,
    onAllowed: () -> Unit,
) {
    if (isTxt) {
        onAllowed()
        return
    }
    val app = context.applicationContext as MoneyApplication
    val store = app.container.entitlementStore
    val gate = app.container.premiumFeatureGate
    val used = store.current().freePdfXlsxExportsUsed
    when (val decision = gate.canExportPdfOrXlsx(used)) {
        is AccessDecision.RequiresPremium -> onPaywall(decision.source)
        AccessDecision.Allowed -> {
            if (!gate.isPremium()) store.incrementPdfXlsxExports()
            onAllowed()
        }
    }
}
