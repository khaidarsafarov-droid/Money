package com.example.money.domain.util

import com.example.money.domain.model.Debtor
import com.example.money.domain.model.DebtType
import com.example.money.settings.AutopilotStrategy
import java.util.Locale

/**
 * On-device financial consultant. No network, no API keys —
 * rule-based intent routing over local finance engines.
 */
object LocalFinancialAdvisor {

    private enum class Lang { RU, EN, TG }

    private fun Locale.toAdvisorLang(): Lang = when {
        language.startsWith("en", ignoreCase = true) -> Lang.EN
        language.startsWith("tg", ignoreCase = true) -> Lang.TG
        else -> Lang.RU
    }

    data class AdviceRequest(
        val rawText: String = "",
        val promptId: String? = null,
    )

    data class AdviceContext(
        val debts: List<Debtor>,
        val totalAccumulatedCents: Long = 0L,
        val remainingToGoalCents: Long = 0L,
        val extraMonthlyCents: Long = 5_000L,
        val extraLabel: String = "",
        val payoffStrategy: AutopilotStrategy = AutopilotStrategy.AVALANCHE,
        val now: Long = System.currentTimeMillis(),
        val locale: Locale = Locale.getDefault(),
    )

    fun resolvePromptId(request: AdviceRequest): String {
        request.promptId?.takeIf { it.isNotBlank() }?.let { return it }
        return classifyIntent(request.rawText)
    }

    fun classifyIntent(text: String): String {
        val t = text.trim().lowercase(Locale.getDefault())
        if (t.isEmpty()) return "overview"
        return when {
            t.contains("мотив") || t.contains("поддерж") || t.contains("motiv") ||
                t.contains("encourage") || t.contains("ангез") -> "motivation"
            t.contains("процент") || t.contains("лавин") || t.contains("avalanche") ||
                t.contains("interest") || t.contains("фоиз") || t.contains("тарма") -> "which_debt_first"
            t.contains("перв") || t.contains("с чего") || t.contains("начать") ||
                t.contains("first") || t.contains("start") || t.contains("snowball") ||
                t.contains("закрыть") || t.contains("оғоз") || t.contains("аввал") -> "which_debt_first"
            t.contains("50") || t.contains("лишн") || t.contains("extra") ||
                t.contains("больш") || t.contains("what if") || t.contains("что если") ||
                t.contains("агар") -> "what_if_extra"
            t.contains("просроч") || t.contains("overdue") || t.contains("urgent") ||
                t.contains("срочн") || t.contains("муҳлат") || t.contains("гузашт") -> "overdue"
            t.contains("цел") || t.contains("goal") || t.contains("копить") ||
                t.contains("накоп") || t.contains("ҳадаф") -> "goals"
            t.contains("бюджет") || t.contains("расход") || t.contains("budget") ||
                t.contains("expense") || t.contains("deposit") || t.contains("пополн") ||
                t.contains("буҷет") || t.contains("хароҷот") -> "budget"
            t.contains("доход") || t.contains("работ") || t.contains("income") ||
                t.contains("заработ") || t.contains("фриланс") || t.contains("даромад") -> "income"
            t.contains("автопилот") || t.contains("autopilot") || t.contains("микро") -> "autopilot"
            t.contains("мне должны") || t.contains("owed") || t.contains("creditor") ||
                t.contains("ба ман қарздор") -> "owes_me"
            t.contains("я должен") || t.contains("i owe") || t.contains("debtor") ||
                t.contains("ман қарздор") -> "i_owe"
            t.contains("свобод") || t.contains("freedom") || t.contains("когда") ||
                t.contains("кай") || t.contains("озод") -> "freedom"
            else -> "overview"
        }
    }

    fun buildReply(request: AdviceRequest, context: AdviceContext): String {
        val promptId = resolvePromptId(request)
        val active = context.debts.filter { !it.isPaid && it.remainingAmountCents > 0L }
        val lang = context.locale.toAdvisorLang()

        if (active.isEmpty() && promptId !in setOf("goals", "budget", "income", "overview", "motivation")) {
            return when (lang) {
                Lang.EN -> "You have no active debts — that’s already a win. Focus on goals or ask about your budget."
                Lang.TG -> "Шумо қарзҳои фаъол надоред — ин аллакай ғалаба аст. Диққатро ба ҳадафҳо ё буҷет равона кунед."
                Lang.RU -> "У вас нет активных долгов — это уже победа. Можно сфокусироваться на целях или бюджете."
            }
        }

        return when (promptId) {
            "which_debt_first" -> whichDebtFirstAdvice(active, context.payoffStrategy, lang)
            "what_if_extra" -> DebtAdvisorTemplates.buildReply(
                promptId = "what_if_extra",
                debts = context.debts,
                extraMonthlyCents = context.extraMonthlyCents,
                now = context.now,
                locale = context.locale,
            )
            "motivation" -> DebtAdvisorTemplates.buildReply(
                promptId = "motivation",
                debts = context.debts,
                extraMonthlyCents = context.extraMonthlyCents,
                now = context.now,
                locale = context.locale,
            )
            "overdue" -> overdueAdvice(active, lang, context.now)
            "goals" -> goalsAdvice(context, lang)
            "budget" -> budgetAdvice(context, lang)
            "income" -> incomeAdvice(active, context, lang)
            "autopilot" -> autopilotAdvice(active, context.payoffStrategy, lang)
            "owes_me" -> owesMeAdvice(context.debts, lang)
            "i_owe" -> iOweAdvice(context.debts, lang)
            "freedom" -> freedomAdvice(active, context, lang, context.extraLabel)
            else -> overviewAdvice(active, context, lang)
        }
    }

    private fun overdueAdvice(active: List<Debtor>, lang: Lang, now: Long): String {
        val overdue = active.filter { DebtDueDateUtils.isOverdue(it.dateDue, now) }
        if (overdue.isEmpty()) {
            return when (lang) {
                Lang.EN -> "No overdue debts right now. Stay on schedule."
                Lang.TG -> "Ҳоло қарзҳои муҳлаташон гузашта нест. Суръатро нигоҳ доред."
                Lang.RU -> "Сейчас нет просроченных долгов. Держите темп."
            }
        }
        val names = overdue.take(3).joinToString(", ") { "«${it.name}»" }
        val total = overdue.sumOf { it.remainingAmountCents } / 100.0
        return when (lang) {
            Lang.EN -> "Overdue: $names. About $${total.toInt()} at risk. Prioritize a payment or a reminder today."
            Lang.TG -> "Муҳлат гузашт: $names. Тақрибан $${total.toInt()} зери хатар аст. Имрӯз пардохт кунед ё ёдоварӣ фиристед."
            Lang.RU -> "Просрочено: $names. Под угрозой около $${total.toInt()}. Сделайте платёж или напомните сегодня."
        }
    }

    private fun goalsAdvice(context: AdviceContext, lang: Lang): String {
        val saved = context.totalAccumulatedCents / 100.0
        val left = context.remainingToGoalCents / 100.0
        return when (lang) {
            Lang.EN -> "Saved toward goals: $${saved.toInt()}. Still needed: $${left.toInt()}. Move a small transfer this week."
            Lang.TG -> "Дар ҳадафҳо аллакай $${saved.toInt()}. То ҳадафҳо $${left.toInt()} боқӣ монд. Ин ҳафта маблағи хурде интиқол диҳед."
            Lang.RU -> "В целях уже $${saved.toInt()}. До целей осталось $${left.toInt()}. Сделайте небольшой перевод на этой неделе."
        }
    }

    private fun budgetAdvice(context: AdviceContext, lang: Lang): String {
        val goalNet = context.totalAccumulatedCents / 100.0
        val debtRemainder = context.debts
            .filter { !it.isPaid && it.remainingAmountCents > 0L }
            .sumOf { it.remainingAmountCents } / 100.0
        return when (lang) {
            Lang.EN -> "Goal money $${goalNet.toInt()} · debt remaining $${debtRemainder.toInt()}. Put extra money on the nearest debt or goal."
            Lang.TG -> "Дар ҳадафҳо $${goalNet.toInt()} · боқимондаи қарзҳо $${debtRemainder.toInt()}. Маблағи озодро ба қарз ё ҳадафи наздиктарин равона кунед."
            Lang.RU -> "В целях $${goalNet.toInt()} · остаток долгов $${debtRemainder.toInt()}. Лишние деньги направьте в ближайший долг или цель."
        }
    }

    private fun incomeAdvice(active: List<Debtor>, context: AdviceContext, lang: Lang): String {
        val projection = DebtFreedomEngine.calculateFreedomProjection(
            debts = active,
            extraMonthlyCents = 10_000L,
            now = context.now,
        )
        val saved = projection.monthsSavedWithExtra ?: 0
        return when (lang) {
            Lang.EN -> "An extra $100/mo could shorten the payoff by ~$saved months. Open Income ideas for freelance options."
            Lang.TG -> "Иловагии $100/моҳ метавонад муҳлати пардохтро тақрибан $saved моҳ кӯтоҳ кунад. «Ғояҳои даромад»-ро кушоед."
            Lang.RU -> "Лишние $100/мес могут сократить срок погашения примерно на $saved мес. Откройте «Идеи дохода»."
        }
    }

    private fun whichDebtFirstAdvice(
        active: List<Debtor>,
        strategy: AutopilotStrategy,
        lang: Lang,
    ): String {
        val target = DebtAutopilotEngine.pickTargetDebt(active, strategy)
            ?: return when (lang) {
                Lang.EN -> "Add an \"I owe\" debt first."
                Lang.TG -> "Аввал қарзи «Ман қарздор»-ро илова кунед."
                Lang.RU -> "Сначала добавьте долг «Я должен»."
            }
        return when (strategy) {
            AutopilotStrategy.AVALANCHE -> {
                val rate = target.interestRateBps / 100.0
                when (lang) {
                    Lang.EN -> "Avalanche: start with «${target.name}» (highest rate ${"%.1f".format(rate)}%)."
                    Lang.TG -> "Стратегияи «Тарма»: аз «${target.name}» оғоз кунед — меъёр ${"%.1f".format(rate)}%."
                    Lang.RU -> "Стратегия «Лавина»: начните с «${target.name}» — ставка ${"%.1f".format(rate)}%."
                }
            }
            AutopilotStrategy.SNOWBALL -> {
                when (lang) {
                    Lang.EN -> "Snowball: start with «${target.name}» — smallest remaining balance for a quick win."
                    Lang.TG -> "Стратегияи «Тӯби барфӣ»: аз «${target.name}» оғоз кунед — хурдтарин боқимонда."
                    Lang.RU -> "Стратегия «Снежный ком»: начните с «${target.name}» — самый маленький остаток."
                }
            }
        }
    }

    private fun autopilotAdvice(active: List<Debtor>, strategy: AutopilotStrategy, lang: Lang): String {
        val target = DebtAutopilotEngine.pickTargetDebt(active, strategy)
        return if (target == null) {
            when (lang) {
                Lang.EN -> "Enable Autopilot in settings to get daily micro-payment reminders."
                Lang.TG -> "Автопилотро дар танзимот фаъол кунед — ёдовариҳои ҳаррӯзаи микропардохт меоянд."
                Lang.RU -> "Включите Автопилот в настройках — будут ежедневные микро-напоминания."
            }
        } else {
            when (lang) {
                Lang.EN -> "Autopilot would nudge «${target.name}» first (${strategy.name.lowercase()}). Turn it on in Settings → Autopilot."
                Lang.TG -> "Автопилот аз «${target.name}» оғоз мекунад (${if (strategy == AutopilotStrategy.AVALANCHE) "тарма" else "тӯби барфӣ"}). Дар Танзимот → Автопилот фаъол кунед."
                Lang.RU -> "Автопилот начнёт с «${target.name}» (${if (strategy == AutopilotStrategy.AVALANCHE) "лавина" else "снежный ком"}). Включите в Настройки → Автопилот."
            }
        }
    }

    private fun owesMeAdvice(debts: List<Debtor>, lang: Lang): String {
        val list = debts.filter { it.debtType == DebtType.CREDITOR && !it.isPaid }
        val total = list.sumOf { it.remainingAmountCents } / 100.0
        return when (lang) {
            Lang.EN -> "${list.size} people owe you ~$${total.toInt()}. Use Remind or WhatsApp from the debt menu."
            Lang.TG -> "Ба шумо ${list.size} нафар ~$${total.toInt()} қарздоранд. Аз менюи қарз ёдоварӣ ё WhatsApp фиристед."
            Lang.RU -> "Вам должны ${list.size} чел. · ~$${total.toInt()}. Напомните через меню долга (WhatsApp / звонок)."
        }
    }

    private fun iOweAdvice(debts: List<Debtor>, lang: Lang): String {
        val list = debts.filter { it.debtType == DebtType.DEBTOR && !it.isPaid }
        val total = list.sumOf { it.remainingAmountCents } / 100.0
        return when (lang) {
            Lang.EN -> "You owe ~$${total.toInt()} across ${list.size} debts."
            Lang.TG -> "Шумо аз рӯи ${list.size} қарз ~$${total.toInt()} қарздоред."
            Lang.RU -> "Вы должны ~$${total.toInt()} по ${list.size} долг(ам)."
        }
    }

    private fun freedomAdvice(
        active: List<Debtor>,
        context: AdviceContext,
        lang: Lang,
        extraLabel: String,
    ): String {
        val projection = DebtFreedomEngine.calculateFreedomProjection(
            debts = active,
            extraMonthlyCents = 0L,
            now = context.now,
        )
        val date = projection.freedomDateMillis?.let { DebtFreedomEngine.isoDateLabel(it) }
        val shownExtra = extraLabel.ifBlank {
            when (lang) {
                Lang.EN -> "an extra payment"
                Lang.TG -> "пардохти иловагӣ"
                Lang.RU -> "доплату"
            }
        }
        return if (date == null) {
            when (lang) {
                Lang.EN -> "Not enough payment history yet for a payoff date. Log a few payments first."
                Lang.TG -> "Барои санаи пардохт ҳоло маълумот кам аст. Аввал чанд пардохт ворид кунед."
                Lang.RU -> "Пока мало данных для даты погашения. Внесите несколько платежей."
            }
        } else {
            when (lang) {
                Lang.EN -> "At your current pace, the debts close around $date. Ask «what if +$shownExtra» to see acceleration."
                Lang.TG -> "Бо суръати ҳозира қарзҳо тақрибан $date пӯшида мешаванд. «Агар +$shownExtra бошад чӣ» пурсед."
                Lang.RU -> "При текущем темпе долги закроются около $date. Спросите «что если +$shownExtra», чтобы увидеть ускорение."
            }
        }
    }

    private fun overviewAdvice(active: List<Debtor>, context: AdviceContext, lang: Lang): String {
        val owedToMe = context.debts.filter { it.debtType == DebtType.CREDITOR && !it.isPaid }
            .sumOf { it.remainingAmountCents } / 100.0
        val iOwe = active.filter { it.debtType == DebtType.DEBTOR }
            .sumOf { it.remainingAmountCents } / 100.0
        val overdue = active.count { DebtDueDateUtils.isOverdue(it.dateDue, context.now) }
        return when (lang) {
            Lang.EN -> "Snapshot: owed to you $${owedToMe.toInt()} · you owe $${iOwe.toInt()} · overdue $overdue. Ask: where to start, budget, or goals."
            Lang.TG -> "Хулоса: ба шумо қарздоранд $${owedToMe.toInt()} · шумо қарздоред $${iOwe.toInt()} · муҳлат гузашт $overdue. Пурсед: аз чӣ оғоз кунам, буҷет ё ҳадафҳо."
            Lang.RU -> "Сводка: вам должны $${owedToMe.toInt()} · вы должны $${iOwe.toInt()} · просрочено $overdue. Спросите: с чего начать, бюджет или цели."
        }
    }

    fun userFacingPromptLabel(
        promptId: String,
        rawText: String,
        en: Boolean,
        extraLabel: String = "",
    ): String {
        if (rawText.isNotBlank()) return rawText.trim()
        return when (promptId) {
            "which_debt_first" -> if (en) "Where should I start?" else "С чего начать?"
            "what_if_extra" -> if (en) "What if I pay +$extraLabel?" else "Что если +$extraLabel?"
            "motivation" -> if (en) "Motivate me" else "Дай мотивацию"
            "overdue" -> if (en) "Any overdue debts?" else "Есть просрочки?"
            "goals" -> if (en) "How are my goals?" else "Как мои цели?"
            "budget" -> if (en) "Budget health?" else "Как бюджет?"
            "income" -> if (en) "Need more income?" else "Нужен доход?"
            "autopilot" -> if (en) "About Autopilot" else "Про автопилот"
            "freedom" -> if (en) "When are the debts paid off?" else "Когда закроются долги?"
            "overview" -> if (en) "Give me an overview" else "Дай сводку"
            else -> promptId
        }
    }
}
