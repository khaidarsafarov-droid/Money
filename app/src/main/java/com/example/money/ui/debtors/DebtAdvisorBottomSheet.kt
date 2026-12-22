package com.example.money.ui.debtors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.money.ui.motion.MoneyModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.ui.components.DialogImeEffect
import com.example.money.ui.components.bringIntoViewOnFocus
import com.example.money.ui.components.scrollAboveIme
import com.example.money.domain.util.Formatters
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.LocalFinancialAdvisor
import com.example.money.settings.AutopilotStrategy
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtAdvisorBottomSheet(
    debts: List<Debtor>,
    messages: List<AdvisorChatMessage>,
    onPromptSelected: (String) -> Unit,
    onFreeText: (String) -> Unit,
    onClearHistory: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    var draft by remember { mutableStateOf("") }
    val extraExample = Formatters.currencyFromCents(5_000L)
    LaunchedEffect(messages.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    MoneyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { BottomSheetDefaults.windowInsets },
    ) {
        DialogImeEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .scrollAboveIme(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.advisor_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdvisorPrompt.entries.forEach { prompt ->
                    MoneyFilterChip(
                        selected = false,
                        onClick = { onPromptSelected(prompt.id) },
                        label = {
                            Text(
                                if (prompt == AdvisorPrompt.WHAT_IF) {
                                    stringResource(prompt.labelRes, extraExample)
                                } else {
                                    stringResource(prompt.labelRes)
                                },
                            )
                        },
                    )
                }
            }

            messages.forEach { message ->
                AdvisorBubble(message = message)
            }

            if (messages.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text(stringResource(R.string.advisor_clear_history))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier
                        .weight(1f)
                        .bringIntoViewOnFocus(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.advisor_input_hint)) },
                )
                IconButton(
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotEmpty()) {
                            onFreeText(text)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = stringResource(R.string.advisor_send),
                    )
                }
            }
        }
    }
}

data class AdvisorChatMessage(
    val role: AdvisorRole,
    val text: String,
)

enum class AdvisorRole {
    USER,
    ADVISOR,
}

private enum class AdvisorPrompt(val id: String, val labelRes: Int) {
    OVERVIEW("overview", R.string.advisor_prompt_overview),
    WHICH_FIRST("which_debt_first", R.string.advisor_prompt_first),
    WHAT_IF("what_if_extra", R.string.advisor_prompt_extra),
    OVERDUE("overdue", R.string.advisor_prompt_overdue),
    GOALS("goals", R.string.advisor_prompt_goals),
    BUDGET("budget", R.string.advisor_prompt_budget),
    MOTIVATION("motivation", R.string.advisor_prompt_motivation),
}

@Composable
private fun AdvisorBubble(message: AdvisorChatMessage) {
    val isAdvisor = message.role == AdvisorRole.ADVISOR
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isAdvisor) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Text(
            text = message.text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

fun buildAdvisorMessages(
    promptId: String,
    debts: List<Debtor>,
    previous: List<AdvisorChatMessage>,
    rawText: String = "",
    totalAccumulatedCents: Long = 0L,
    remainingToGoalCents: Long = 0L,
    payoffStrategy: AutopilotStrategy = AutopilotStrategy.AVALANCHE,
    locale: Locale = Locale.getDefault(),
): List<AdvisorChatMessage> {
    val en = locale.language.startsWith("en", ignoreCase = true)
    val request = LocalFinancialAdvisor.AdviceRequest(rawText = rawText, promptId = promptId)
    val resolvedId = LocalFinancialAdvisor.resolvePromptId(request)
    val extraLabel = Formatters.currencyFromCents(
        5_000L,
        debts.map { it.currency }.filter { it.isNotBlank() }.distinct().singleOrNull()
            ?: Formatters.activeRegion.currencyCode,
    )
    val promptLabel = LocalFinancialAdvisor.userFacingPromptLabel(resolvedId, rawText, en, extraLabel)
    val context = LocalFinancialAdvisor.AdviceContext(
        debts = debts,
        totalAccumulatedCents = totalAccumulatedCents,
        remainingToGoalCents = remainingToGoalCents,
        payoffStrategy = payoffStrategy,
        locale = locale,
        extraLabel = extraLabel,
    )
    val reply = LocalFinancialAdvisor.buildReply(request.copy(promptId = resolvedId), context)
    return previous + AdvisorChatMessage(AdvisorRole.USER, promptLabel) +
        AdvisorChatMessage(AdvisorRole.ADVISOR, reply)
}
