package com.example.money.ui.clients

import com.example.money.domain.model.Client
import com.example.money.domain.model.Debtor

internal fun clientCanCall(client: Client): Boolean = client.phone.isNotBlank()

internal fun clientOpenDebts(debts: List<Debtor>): List<Debtor> =
    debts.filter { !it.isPaid && it.remainingAmountCents > 0L }

internal fun clientPrimaryPaymentDebt(debts: List<Debtor>): Debtor? =
    clientOpenDebts(debts).maxByOrNull { it.remainingAmountCents }
