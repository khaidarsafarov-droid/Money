package com.example.money.export

import android.content.Context
import com.example.money.data.backup.readable.ReadableBackupHumanText
import com.example.money.data.backup.readable.ReadableBackupTxtCodec
import com.example.money.domain.backup.BackupBundle
import java.io.File

object ReadableBackupPdfWriter {
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val FOOTER_HEIGHT = 28f
    const val ATTACHMENT_NAME = "money-backup.txt"

    fun write(context: Context, file: File, bundle: BackupBundle): Int {
        val fontBytes = context.assets.open("fonts/onest.ttf").use { it.readBytes() }
        return write(file, bundle, TrueTypeFont(fontBytes))
    }

    fun encode(context: Context, bundle: BackupBundle): ByteArray {
        val fontBytes = context.assets.open("fonts/onest.ttf").use { it.readBytes() }
        return encode(bundle, TrueTypeFont(fontBytes))
    }

    internal fun write(file: File, bundle: BackupBundle, font: TrueTypeFont): Int {
        file.parentFile?.mkdirs()
        val bytes = encode(bundle, font)
        file.writeBytes(bytes)
        return pageCount(bytes)
    }

    internal fun encode(bundle: BackupBundle, font: TrueTypeFont): ByteArray {
        val attachment = ReadableBackupTxtCodec.encode(bundle)
        val document = UnicodePdfDocument(
            font = font,
            pageWidth = PAGE_WIDTH,
            pageHeight = PAGE_HEIGHT,
            embeddedFile = PdfEmbeddedFile(ATTACHMENT_NAME, attachment),
        )
        val lines = ReadableBackupHumanText.render(bundle).lines()
        var pageNumber = 1
        var page = document.startPage()
        var y = MARGIN
        val contentWidth = PAGE_WIDTH - MARGIN * 2

        fun newPage() {
            drawFooter(page, pageNumber, font)
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage()
            y = MARGIN
        }

        lines.forEach { rawLine ->
            val line = rawLine.ifBlank { " " }
            val size = when {
                line == "Финансовый Контроль" -> 18f
                line.startsWith("===") -> 13f
                else -> 11f
            }
            val wrapped = font.wrap(line, size, contentWidth)
            wrapped.forEach { part ->
                if (y + size + 4f > PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT) {
                    newPage()
                }
                val gray = if (line.startsWith("===")) 0f else 0.1f
                page.drawText(part, MARGIN, y + size, size, gray, gray, gray)
                y += size + 4f
            }
        }
        drawFooter(page, pageNumber, font)
        document.finishPage(page)
        return document.toBytes()
    }

    private fun drawFooter(page: UnicodePdfDocument.PdfPage, pageNumber: Int, font: TrueTypeFont) {
        val label = "Страница $pageNumber"
        page.drawText(label, MARGIN, PAGE_HEIGHT - 18f, 10f, 0.3f, 0.3f, 0.3f)
    }

    private fun pageCount(bytes: ByteArray): Int {
        val text = bytes.toString(Charsets.ISO_8859_1)
        return Regex("/Count (\\d+)").find(text)?.groupValues?.get(1)?.toInt() ?: 0
    }
}
