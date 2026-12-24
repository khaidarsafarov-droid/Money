package com.example.money.data.backup.readable

import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupDebtAdvance
import com.example.money.domain.backup.BackupDebtPayment
import com.example.money.domain.backup.BackupDebtor
import com.example.money.domain.backup.BackupGoal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal object ReadableBackupHumanText {
    fun render(bundle: BackupBundle): String = buildString {
        appendLine("Финансовый Контроль")
        appendLine("Резервная копия")
        appendLine("Создана: ${formatDateTime(bundle.manifest.createdAtEpochMillis)}")
        appendLine("Версия приложения: ${bundle.manifest.appVersionName}")
        appendLine()
        appendLine("Этот файл можно открыть и прочитать. Ниже — долги, платежи и цели.")
        appendLine("Для восстановления используйте этот же файл в приложении.")
        appendLine()

        appendLine("=== ДОЛГИ ===")
        if (bundle.debtors.isEmpty()) {
            appendLine("Долгов нет.")
        } else {
            bundle.debtors.forEachIndexed { index, debtor ->
                appendLine("${index + 1}. ${debtor.name}")
                appendLine("   Направление: ${debtDirection(debtor)}")
                appendLine("   Сумма: ${formatMoney(debtor.targetAmountCents, debtor.currency)}")
                appendLine("   Остаток: ${formatMoney(remainingCents(debtor), debtor.currency)}")
                appendLine("   Валюта: ${debtor.currency}")
                appendLine("   Статус: ${debtor.status}")
                if (debtor.mode == "PROFESSIONAL") {
                    appendLine("   Режим: Бизнес")
                }
                appendLine("   Выдано: ${formatDate(debtor.dateGivenEpochMillis)}")
                appendLine("   Срок: ${formatDate(debtor.dateDueEpochMillis)}")
                if (debtor.phone.isNotBlank()) appendLine("   Телефон: ${debtor.phone}")
                if (debtor.email.isNotBlank()) appendLine("   Почта: ${debtor.email}")
                if (debtor.note.isNotBlank()) appendLine("   Комментарий: ${debtor.note}")
                appendLine()
            }
        }

        appendLine("=== ИСТОРИЯ ПЛАТЕЖЕЙ ===")
        val debtorNames = bundle.debtors.associate { it.syncId to it.name }
        if (bundle.debtPayments.isEmpty() && bundle.debtAdvances.isEmpty()) {
            appendLine("Платежей нет.")
        } else {
            bundle.debtAdvances.forEach { advance ->
                appendLine(formatAdvance(advance, debtorNames[advance.debtorSyncId]))
            }
            bundle.debtPayments.forEach { payment ->
                appendLine(formatPayment(payment, debtorNames[payment.debtorSyncId]))
            }
        }
        appendLine()

        appendLine("=== ЦЕЛИ ===")
        if (bundle.goals.isEmpty()) {
            appendLine("Целей нет.")
        } else {
            bundle.goals.forEachIndexed { index, goal ->
                appendLine("${index + 1}. ${goal.name}")
                appendLine("   Накоплено: ${formatMoney(goal.currentAmountCents, goal.currency)}")
                appendLine("   Цель: ${formatMoney(goal.targetAmountCents, goal.currency)}")
                goal.deadlineEpochMillis?.let { appendLine("   Срок: ${formatDate(it)}") }
                appendLine()
            }
        }

        if (bundle.clients.isNotEmpty()) {
            appendLine("=== КОНТАКТЫ ===")
            bundle.clients.filterNot { it.deleted }.forEach { client ->
                appendLine("- ${client.name}")
                if (client.phone.isNotBlank()) appendLine("  Телефон: ${client.phone}")
                if (!client.email.isNullOrBlank()) appendLine("  Почта: ${client.email}")
                if (client.note.isNotBlank()) appendLine("  Комментарий: ${client.note}")
            }
            appendLine()
        }
    }

    fun debtDirection(debtor: BackupDebtor): String =
        if (debtor.debtType.equals("DEBTOR", ignoreCase = true)) "Я должен" else "Мне должны"

    fun remainingCents(debtor: BackupDebtor): Long =
        (debtor.targetAmountCents - debtor.currentAmountCents).coerceAtLeast(0L)

    fun formatMoney(cents: Long, currency: String): String =
        String.format(Locale.US, "%.2f %s", cents / 100.0, currency)

    fun formatDate(epochMillis: Long): String = dateFormat("dd.MM.yyyy").format(Date(epochMillis))

    fun formatDateTime(epochMillis: Long): String =
        dateFormat("dd.MM.yyyy HH:mm").format(Date(epochMillis))

    private fun formatPayment(payment: BackupDebtPayment, debtorName: String?): String =
        "${formatDate(payment.paidAtEpochMillis)} · ${debtorName ?: payment.debtorSyncId} · платёж ${
            formatMoney(payment.amountCents, payment.currency)
        }"

    private fun formatAdvance(advance: BackupDebtAdvance, debtorName: String?): String {
        val note = if (advance.note.isBlank()) "" else " · ${advance.note}"
        return "${formatDate(advance.givenAtEpochMillis)} · ${debtorName ?: advance.debtorSyncId} · добавлено ${
            formatMoney(advance.amountCents, advance.currency)
        }$note"
    }

    private fun dateFormat(pattern: String): SimpleDateFormat =
        SimpleDateFormat(pattern, Locale.forLanguageTag("ru-RU")).apply {
            timeZone = TimeZone.getDefault()
        }
}
