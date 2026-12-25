package com.example.money.domain.util

import com.example.money.domain.model.DebtType
import java.util.Locale

object DebtOperationLabels {
    private val language: String
        get() = Locale.getDefault().language.lowercase(Locale.ROOT)

    private val isEnglish: Boolean
        get() = language.startsWith("en")

    private val isTajik: Boolean
        get() = language.startsWith("tg")

    val categoryDebt: String
        get() = when {
            isEnglish -> "Debt"
            isTajik -> "Қарз"
            else -> "Долг"
        }

    fun creationNote(name: String): String = when {
        isEnglish -> "Debt: $name"
        isTajik -> "Қарз: $name"
        else -> "Долг: $name"
    }

    fun returnNote(name: String): String = when {
        isEnglish -> "Return from $name"
        isTajik -> "Баргардонидан аз $name"
        else -> "Возврат от $name"
    }

    fun paymentNote(name: String): String = when {
        isEnglish -> "Payment to $name"
        isTajik -> "Пардохт ба $name"
        else -> "Оплата $name"
    }

    fun creationTransferNote(debtType: DebtType, name: String): String = when (debtType) {
        DebtType.CREDITOR -> creationNote(name)
        DebtType.DEBTOR -> creationNote(name)
    }
}
