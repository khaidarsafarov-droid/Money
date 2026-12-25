package com.example.money.settings

import com.example.money.domain.util.DebtOperationLabels
import com.example.money.domain.util.LocalFinancialAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppLanguageTest {

    @Test
    fun fromStored_parsesKnownValues() {
        assertEquals(AppLanguage.RU, AppLanguage.fromStored("RU"))
        assertEquals(AppLanguage.EN, AppLanguage.fromStored("en"))
        assertEquals(AppLanguage.TG, AppLanguage.fromStored("TG"))
        assertEquals(AppLanguage.TG, AppLanguage.fromStored("tg"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("SYSTEM"))
    }

    @Test
    fun toLocale_returnsExpectedTags() {
        assertNull(AppLanguage.SYSTEM.toLocale())
        assertEquals("ru-RU", AppLanguage.RU.toLocale()?.toLanguageTag())
        assertEquals("en-US", AppLanguage.EN.toLocale()?.toLanguageTag())
        assertEquals("tg-TJ", AppLanguage.TG.toLocale()?.toLanguageTag())
    }

    @Test
    fun tajikLabelsAndAdvisor_useTajikText() {
        val previous = Locale.getDefault()
        try {
            val tg = Locale.forLanguageTag("tg-TJ")
            Locale.setDefault(tg)
            assertEquals("Қарз", DebtOperationLabels.categoryDebt)
            assertEquals("Қарз: Али", DebtOperationLabels.creationNote("Али"))
            assertEquals("Баргардонидан аз Али", DebtOperationLabels.returnNote("Али"))
            assertEquals("Пардохт ба Али", DebtOperationLabels.paymentNote("Али"))

            val reply = LocalFinancialAdvisor.buildReply(
                LocalFinancialAdvisor.AdviceRequest(promptId = "overview"),
                LocalFinancialAdvisor.AdviceContext(debts = emptyList(), locale = tg),
            )
            assertTrue(reply.contains("Хулоса:"))
            assertEquals("goals", LocalFinancialAdvisor.classifyIntent("Ҳадафҳои ман"))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
