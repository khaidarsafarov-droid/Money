package com.example.money.domain.util

import com.example.money.domain.model.Debtor
import com.example.money.domain.model.DebtType
import com.example.money.settings.AutopilotSettings
import com.example.money.settings.AutopilotStrategy
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

object DebtAutopilotEngine {

    data class MicroPaymentPlan(
        val debtorId: Long,
        val debtorName: String,
        val amountCents: Long,
    )

    fun pickTargetDebt(debts: List<Debtor>, strategy: AutopilotStrategy): Debtor? {
        val active = debts.filter {
            it.debtType == DebtType.DEBTOR && !it.isPaid && it.remainingAmountCents > 0L
        }
        if (active.isEmpty()) return null
        return when (strategy) {
            AutopilotStrategy.SNOWBALL -> active.minByOrNull { it.remainingAmountCents }
            AutopilotStrategy.AVALANCHE -> active.sortedWith(
                compareByDescending<Debtor> { it.interestRateBps }
                    .thenBy { it.dateDue }
                    .thenByDescending { it.remainingAmountCents },
            ).firstOrNull()
        }
    }

    fun planMicroPayment(debts: List<Debtor>, settings: AutopilotSettings): MicroPaymentPlan? {
        if (!settings.enabled) return null
        val target = pickTargetDebt(debts, settings.strategy) ?: return null
        val amount = minOf(
            microPaymentAmountCents(settings),
            target.remainingAmountCents,
        )
        if (amount <= 0L) return null
        return MicroPaymentPlan(
            debtorId = target.id,
            debtorName = target.name,
            amountCents = amount,
        )
    }

    private fun microPaymentAmountCents(settings: AutopilotSettings): Long {
        val base = max(100L, settings.dailyAmountCents)
        return if (settings.roundPaymentsToTen) roundPaymentToTenCents(base) else base
    }

    fun roundPaymentToTenCents(amountCents: Long): Long {
        if (amountCents <= 0L) return amountCents
        val dollars = ceil(amountCents / 100.0).toLong()
        val roundedDollars = ((dollars + 9) / 10) * 10
        return roundedDollars * 100
    }
}

object DebtAdvisorTemplates {

    fun buildReply(
        promptId: String,
        debts: List<Debtor>,
        extraMonthlyCents: Long = 5_000L,
        now: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val lang = locale.language.lowercase(Locale.ROOT)
        val isEn = lang.startsWith("en")
        val isTg = lang.startsWith("tg")
        val active = debts.filter { !it.isPaid && it.remainingAmountCents > 0L }
        if (active.isEmpty()) {
            return when {
                isEn -> "You have no active debts — that’s already a win. Focus on your goals."
                isTg -> "Шумо қарзҳои фаъол надоред — ин аллакай ғалаба аст. Диққатро ба ҳадафҳо равона кунед."
                else -> "У вас нет активных долгов — это уже победа. Можно сфокусироваться на целях."
            }
        }

        return when (promptId) {
            "which_debt_first" -> {
                val hasHighRate = active.any { it.interestRateBps > 0 }
                val avalanche = DebtAutopilotEngine.pickTargetDebt(active, AutopilotStrategy.AVALANCHE)
                val snowball = DebtAutopilotEngine.pickTargetDebt(active, AutopilotStrategy.SNOWBALL)
                if (hasHighRate && avalanche != null) {
                    val rate = String.format(locale, "%.1f", avalanche.interestRateBps / 100.0)
                    when {
                        isEn -> "Avalanche strategy: start with “${avalanche.name}” — the highest rate ($rate%). Closing high-rate debt saves on interest."
                        isTg -> "Стратегияи «Тарма»: аз «${avalanche.name}» оғоз кунед — фоизи баландтарин ($rate%). Бо бастани он дар фоиз сарфа мекунед."
                        else -> "Стратегия «Лавина»: начните с «${avalanche.name}» — самая высокая ставка ($rate%). Закрыв «плохие» долги, вы сэкономите на процентах."
                    }
                } else {
                    val target = snowball ?: return when {
                        isEn -> "Add a debt to the app first."
                        isTg -> "Аввал ба барнома қарз илова кунед."
                        else -> "Сначала добавьте долг в приложение."
                    }
                    when {
                        isEn -> "Start with “${target.name}” — it has the smallest remaining balance. A quick win builds momentum."
                        isTg -> "Аз «${target.name}» оғоз кунед — бақияи хурдтарин аст. Ғалабаи зуд барои дигарон қувва медиҳад."
                        else -> "Начните с «${target.name}» — это самый маленький остаток. Быстрая победа даст энергию закрыть остальные."
                    }
                }
            }
            "what_if_extra" -> {
                val boosted = DebtFreedomEngine.calculateFreedomProjection(
                    debts = active,
                    extraMonthlyCents = extraMonthlyCents,
                    now = now,
                )
                val extra = (extraMonthlyCents / 100.0).toInt()
                val saved = boosted.monthsSavedWithExtra ?: 0
                if (saved > 0) {
                    when {
                        isEn -> "+$extra/mo will shorten your path by about $saved mo. A meaningful shift without extreme effort."
                        isTg -> "+$extra дар моҳ роҳро тақрибан $saved моҳ кӯтоҳ мекунад. Ин пешравии назаррас аст."
                        else -> "+$extra/мес сократит путь примерно на $saved мес. Это ощутимый сдвиг без героических усилий."
                    }
                } else {
                    when {
                        isEn -> "+$extra/mo will speed up payoff. Try it for one month and watch the target date move closer."
                        isTg -> "+$extra дар моҳ пардохтро метезонад. Як моҳ санҷед ва бинед, ки сана чӣ гуна наздик мешавад."
                        else -> "+$extra/мес ускорит погашение. Попробуйте один месяц — и посмотрите, как сдвинется дата."
                    }
                }
            }
            "motivation" -> {
                val projection = DebtFreedomEngine.calculateFreedomProjection(active, now = now)
                val closed = debts.count { it.isPaid }
                val date = projection.freedomDateMillis?.let { DebtFreedomEngine.isoDateLabel(it) }
                if (date == null) {
                    when {
                        isEn -> "You have already closed $closed debt(s). Keep going — every payment brings you closer."
                        isTg -> "Шумо аллакай $closed қарзро бастед. Идома диҳед — ҳар як пардохт ҳадафро наздик мекунад."
                        else -> "Вы уже закрыли $closed долг(ов). Продолжайте — каждый платёж приближает цель."
                    }
                } else {
                    when {
                        isEn -> "At your current pace, debts will be paid off by $date. Every payment moves that date closer."
                        isTg -> "Бо суръати кунунӣ қарзҳо то $date баста мешаванд. Ҳар як пардохт ин санаро наздиктар мекунад."
                        else -> "При текущем темпе долги закроются $date. Каждый платёж сдвигает эту дату ближе."
                    }
                }
            }
            else -> when {
                isEn -> "Ask about your debts and I’ll suggest the next step."
                isTg -> "Дар бораи қарзҳо пурсед — қадами навбатиро мегӯям."
                else -> "Спросите про долги — я подскажу следующий шаг."
            }
        }
    }
}
