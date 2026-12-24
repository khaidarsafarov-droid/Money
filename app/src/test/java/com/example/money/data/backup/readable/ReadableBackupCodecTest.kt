package com.example.money.data.backup.readable

import com.example.money.data.backup.BackupBundleCodec
import com.example.money.ui.settings.sampleBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ru-rRU")
class ReadableBackupCodecTest {

    private val codec = ReadableBackupCodec(RuntimeEnvironment.getApplication())
    private val bundleCodec = BackupBundleCodec()

    @Test
    fun txtRoundTripKeepsCyrillicDebtsPaymentsAndGoals() {
        val source = sampleBundle()
        val encoded = codec.encode(source, ReadableBackupFormat.TXT)
        val text = encoded.toString(Charsets.UTF_8)

        assertTrue(text.contains("Анна Иванова"))
        assertTrue(text.contains("Мне должны"))
        assertTrue(text.contains("заняла на билеты"))
        assertTrue(text.contains("Отпуск"))
        assertTrue(text.contains("История платежей") || text.contains("ИСТОРИЯ ПЛАТЕЖЕЙ"))

        val decoded = codec.decode(encoded, "backup.txt")
        assertEquals(bundleCodec.canonicalize(source), decoded)
        assertEquals("Анна Иванова", decoded.debtors.single().name)
    }

    @Test
    fun excelRoundTripKeepsCyrillicAndOpensAsWorkbook() {
        val source = sampleBundle()
        val encoded = codec.encode(source, ReadableBackupFormat.XLSX)

        assertEquals('P'.code.toByte(), encoded[0])
        assertEquals('K'.code.toByte(), encoded[1])
        val decoded = codec.decode(encoded, "backup.xlsx")
        assertEquals(bundleCodec.canonicalize(source), decoded)
        assertEquals("заняла на билеты", decoded.debtors.single().note)
        assertEquals("Отпуск", decoded.goals.single().name)
    }

    @Test
    fun pdfRoundTripIsReadableAndRestorable() {
        val source = sampleBundle()
        val encoded = codec.encode(source, ReadableBackupFormat.PDF)
        val pdfText = encoded.toString(Charsets.ISO_8859_1)

        assertEquals("%PDF", encoded.copyOfRange(0, 4).toString(Charsets.US_ASCII))
        assertTrue(pdfText.contains("ToUnicode"))
        assertTrue(pdfText.contains("EmbeddedFile"))
        assertTrue(encoded.toString(Charsets.UTF_8).contains("Анна Иванова") || pdfText.contains(ReadableBackupPayload.BEGIN_MARKER))

        val decoded = codec.decode(encoded, "backup.pdf")
        assertEquals(bundleCodec.canonicalize(source), decoded)
        assertEquals("+998901112233", decoded.debtors.single().phone)
    }

    @Test
    fun txtRoundTripKeepsBusinessDebtMode() {
        val source = sampleBundle().let { bundle ->
            bundle.copy(
                debtors = bundle.debtors.map { it.copy(mode = "PROFESSIONAL", name = "Клиент Магазин") },
            )
        }
        val encoded = codec.encode(source, ReadableBackupFormat.TXT)
        val text = encoded.toString(Charsets.UTF_8)
        assertTrue(text.contains("Клиент Магазин"))
        assertTrue(text.contains("Режим: Бизнес"))

        val decoded = codec.decode(encoded, "backup.txt")
        assertEquals("PROFESSIONAL", decoded.debtors.single().mode)
        assertEquals("Клиент Магазин", decoded.debtors.single().name)
    }

    @Test
    fun previewCountsMatchDecodedBundle() {
        val source = sampleBundle()
        val preview = codec.preview(codec.encode(source, ReadableBackupFormat.TXT), "copy.txt")
        assertEquals(1, preview.recordCounts.goals)
        assertEquals(1, preview.recordCounts.debtors)
        assertEquals(1, preview.recordCounts.debtPayments)
    }
}
