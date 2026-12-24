package com.example.money.ui.debtors

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.Debtor
import com.example.money.messaging.MessagingChannel
import com.example.money.settings.PersonalBranchSettings
import com.example.money.ui.components.MoneyFormSheet
import com.example.money.ui.theme.MoneySpacing
import kotlinx.coroutines.launch

@Composable
fun DebtMessageChannelSheet(
    debtor: Debtor,
    settings: PersonalBranchSettings,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val options = DebtReminderShare.channelOptions(context, debtor)
    val hasEnabledChannel = options.any { it.enabled }
    val contact = DebtReminderShare.resolveContact(context, debtor)
    val openPaywall = com.example.money.ui.premium.LocalOpenPaywall.current
    val app = context.applicationContext as? com.example.money.MoneyApplication
    var selectedTone by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(com.example.money.domain.premium.ReminderTone.SOFT)
    }
    var selectedLanguage by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(com.example.money.domain.premium.ReminderLanguage.RUSSIAN)
    }
    var usePremiumTemplate by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    MoneyFormSheet(
        title = stringResource(R.string.debt_remind_chooser_title),
        onDismiss = onDismiss,
    ) {
        if (contact.phone.isBlank() && contact.email.isBlank()) {
            Text(
                text = stringResource(R.string.debt_remind_add_contact_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(stringResource(R.string.reminder_templates_title), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            listOf(
                com.example.money.domain.premium.ReminderTone.SOFT to R.string.reminder_tone_soft,
                com.example.money.domain.premium.ReminderTone.SHOP to R.string.reminder_tone_shop,
                com.example.money.domain.premium.ReminderTone.BUSINESS to R.string.reminder_tone_business,
            ).forEach { (tone, label) ->
                androidx.compose.material3.FilterChip(
                    selected = usePremiumTemplate && selectedTone == tone,
                    onClick = {
                        scope.launch {
                            val host = app ?: return@launch
                            val decision = host.container.premiumFeatureGate.canUsePoliteTemplates()
                            if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                                openPaywall(decision.source)
                            } else {
                                selectedTone = tone
                                usePremiumTemplate = true
                            }
                        }
                    },
                    label = { Text(stringResource(label)) },
                )
            }
        }
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.FilterChip(
                selected = selectedLanguage == com.example.money.domain.premium.ReminderLanguage.RUSSIAN,
                onClick = { selectedLanguage = com.example.money.domain.premium.ReminderLanguage.RUSSIAN },
                label = { Text(stringResource(R.string.reminder_lang_ru)) },
            )
            androidx.compose.material3.FilterChip(
                selected = selectedLanguage == com.example.money.domain.premium.ReminderLanguage.TAJIK,
                onClick = {
                        scope.launch {
                            val host = app ?: return@launch
                            val decision = host.container.premiumFeatureGate.canUsePoliteTemplates()
                            if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                                openPaywall(decision.source)
                            } else {
                                selectedLanguage = com.example.money.domain.premium.ReminderLanguage.TAJIK
                                usePremiumTemplate = true
                            }
                        }
                },
                label = { Text(stringResource(R.string.reminder_lang_tg)) },
            )
        }
        if (usePremiumTemplate) {
            Text(
                text = com.example.money.domain.premium.PoliteReminderTemplates.render(
                    tone = selectedTone,
                    language = selectedLanguage,
                    name = debtor.name,
                    balance = com.example.money.domain.util.Formatters.currencyFromCents(
                        debtor.remainingAmountCents,
                        debtor.currency,
                    ),
                    dueDate = com.example.money.domain.util.Formatters.shortDate(debtor.dateDue),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        options.forEach { option ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = option.enabled) {
                        if (usePremiumTemplate) {
                            DebtReminderShare.send(
                                context = context,
                                debtor = debtor,
                                channel = option.channel,
                                useDirectSms = settings.debtDirectSmsEnabled,
                                overrideBody = com.example.money.domain.premium.PoliteReminderTemplates.render(
                                    tone = selectedTone,
                                    language = selectedLanguage,
                                    name = debtor.name,
                                    balance = com.example.money.domain.util.Formatters.currencyFromCents(
                                        debtor.remainingAmountCents,
                                        debtor.currency,
                                    ),
                                    dueDate = com.example.money.domain.util.Formatters.shortDate(debtor.dateDue),
                                ),
                            )
                        } else {
                            DebtReminderShare.send(
                                context = context,
                                debtor = debtor,
                                channel = option.channel,
                                useDirectSms = settings.debtDirectSmsEnabled,
                            )
                        }
                        onDismiss()
                    }
                    .padding(vertical = MoneySpacing.sm),
            ) {
                Text(
                    text = option.channel.label(),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (option.enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (!option.enabled && option.disabledReasonRes != null) {
                    Text(
                        text = stringResource(option.disabledReasonRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (!hasEnabledChannel) {
            Text(
                text = stringResource(R.string.debt_remind_no_contact),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun MessagingChannel.label(): String = stringResource(
    when (this) {
        MessagingChannel.SMS -> R.string.messaging_channel_sms
        MessagingChannel.WHATSAPP -> R.string.messaging_channel_whatsapp
        MessagingChannel.TELEGRAM -> R.string.messaging_channel_telegram
        MessagingChannel.EMAIL -> R.string.messaging_channel_email
    },
)
