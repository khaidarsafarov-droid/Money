package com.example.money.export

import com.example.money.domain.model.DebtAdvance
import com.example.money.domain.model.DebtPayment
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.util.DebtHistoryStatementEngine
import com.example.money.domain.util.Formatters
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ru-rRU")
class DebtHistoryPdfWriterTest {

    @Before
    fun setLocale() {
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
    }

    @Test
    fun formatsCyrillicStatementWithRealAmounts() {
        val context = RuntimeEnvironment.getApplication()
        val anna = debtor(
            name = "Анна Иванова",
            type = DebtType.CREDITOR,
            target = 12_500,
            current = 2_500,
            note = "заняла на билеты",
            payments = listOf(payment(2_500, 2_000)),
        )
        val statement = DebtHistoryStatementEngine.build("Анна Иванова", listOf(anna), 3_000)
        val formatted = DebtHistoryStatementFormatter.format(context, statement)

        assertTrue(formatted.personLine.contains("Анна Иванова"))
        assertTrue(formatted.title.contains("Выписка") || formatted.title.contains("Debt"))
        assertTrue(formatted.summaryLines.any { it.contains(Formatters.currencyFromCents(10_000, "USD")) })
        assertTrue(formatted.rows.any { it.note.contains("заняла на билеты") })
        assertTrue(formatted.rows.any { it.action.contains("Взял") || it.action.contains("Borrowed") })
        formatted.summaryLines.forEach { line ->
            assertFalse(line.contains(Formatters.MASKED_AMOUNT))
        }
        formatted.rows.forEach { row ->
            assertFalse(row.amount.contains(Formatters.MASKED_AMOUNT))
            assertFalse(row.remaining.contains(Formatters.MASKED_AMOUNT))
        }
    }

    @Test
    fun writesReadablePdfForBothDirections() {
        val context = RuntimeEnvironment.getApplication()
        val debts = listOf(
            debtor(id = 1, name = "Иван", type = DebtType.CREDITOR, target = 8_000, current = 3_000, payments = listOf(payment(3_000, 2_000, 1))),
            debtor(id = 2, name = "Иван", type = DebtType.DEBTOR, target = 1_500, current = 500, payments = listOf(payment(500, 4_000, 2))),
        )
        val file = DebtHistoryShare.writeStatementFile(context, "Иван", debts, generatedAt = 5_000)

        assertTrue(file.exists())
        assertTrue(file.name.startsWith("debt-history-"))
        assertTrue(file.name.endsWith(".pdf"))
        assertEquals("%PDF", file.readBytes().copyOfRange(0, 4).toString(Charsets.US_ASCII))
        assertEquals(1, pageCount(file))
        assertTrue(file.length() > 500)
    }

    @Test
    fun paginatesLongCyrillicHistory() {
        val context = RuntimeEnvironment.getApplication()
        val payments = (1..40).map { index ->
            payment(amount = 100, at = 2_000L + index, debtorId = 1)
        }
        val advances = (1..40).map { index ->
            DebtAdvance(
                debtorId = 1,
                amountCents = 200,
                currency = "USD",
                givenAt = 1_000L + index,
                note = "повторная выдача номер $index для проверки переноса строк",
            )
        }
        val debtor = debtor(
            name = "Екатерина",
            type = DebtType.CREDITOR,
            target = 8_000,
            current = 4_000,
            advances = advances,
            payments = payments,
        )
        val statement = DebtHistoryStatementEngine.build("Екатерина", listOf(debtor), 9_000)
        val formatted = DebtHistoryStatementFormatter.format(context, statement)
        val file = File(context.cacheDir, "long-history.pdf")
        val pages = DebtHistoryPdfWriter.write(context, file, formatted)

        assertTrue(formatted.rows.size >= 80)
        assertTrue(pages > 1)
        assertEquals(pages, pageCount(file))
        assertTrue(file.readBytes().copyOfRange(0, 4).toString(Charsets.US_ASCII) == "%PDF")
        val pdfText = file.readBytes().toString(Charsets.ISO_8859_1)
        assertTrue(pdfText.contains("ToUnicode"))
        assertTrue(pdfText.contains("/Count $pages"))
    }

    private fun pageCount(file: File): Int {
        val pdfText = file.readBytes().toString(Charsets.ISO_8859_1)
        val match = Regex("/Count (\\d+)").find(pdfText)
        return match?.groupValues?.get(1)?.toInt() ?: 0
    }

    private fun debtor(
        id: Long = 1,
        name: String,
        type: DebtType,
        target: Long,
        current: Long = 0,
        note: String = "",
        advances: List<DebtAdvance> = emptyList(),
        payments: List<DebtPayment> = emptyList(),
    ) = Debtor(
        id = id,
        name = name,
        targetAmountCents = target,
        currentAmountCents = current,
        debtType = type,
        note = note,
        dateGiven = 1_000L,
        dateDue = 8_000L,
        advances = advances,
        paymentHistory = payments,
    )

    private fun payment(amount: Long, at: Long, debtorId: Long = 1) = DebtPayment(
        debtorId = debtorId,
        amountCents = amount,
        currency = "USD",
        paidAt = at,
    )
}
