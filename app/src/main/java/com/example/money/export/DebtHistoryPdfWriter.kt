package com.example.money.export

import android.content.Context
import java.io.File

object DebtHistoryPdfWriter {
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val FOOTER_HEIGHT = 28f

    fun write(context: Context, file: File, statement: FormattedDebtHistoryStatement): Int {
        val fontBytes = context.assets.open("fonts/onest.ttf").use { it.readBytes() }
        return write(file, statement, TrueTypeFont(fontBytes))
    }

    internal fun write(file: File, statement: FormattedDebtHistoryStatement, font: TrueTypeFont): Int {
        file.parentFile?.mkdirs()
        val document = UnicodePdfDocument(font, PAGE_WIDTH, PAGE_HEIGHT)
        val painter = StatementPainter(statement, font)
        var pageNumber = 1
        var page = document.startPage()
        var y = painter.drawHeader(page)

        if (statement.rows.isEmpty()) {
            painter.drawWrapped(page, statement.emptyHistory, MARGIN, y, PAGE_WIDTH - MARGIN * 2, 11f, 0f, 0f, 0f)
        } else {
            y = painter.drawTableHeader(page, y)
            statement.rows.forEach { row ->
                val rowHeight = painter.measureRow(row)
                if (y + rowHeight > PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT) {
                    painter.drawFooter(page, pageNumber)
                    document.finishPage(page)
                    pageNumber += 1
                    page = document.startPage()
                    y = painter.drawContinuationHeader(page)
                    y = painter.drawTableHeader(page, y)
                }
                y = painter.drawRow(page, row, y, pageNumber)
            }
        }

        painter.drawFooter(page, pageNumber)
        document.finishPage(page)
        document.writeTo(file)
        return document.pageCount
    }

    private class StatementPainter(
        private val statement: FormattedDebtHistoryStatement,
        private val font: TrueTypeFont,
    ) {
        private val contentWidth = PAGE_WIDTH - (MARGIN * 2)
        private val colDate = 78f
        private val colAction = 118f
        private val colAmount = 78f
        private val colRemaining = 118f
        private val colNote = contentWidth - colDate - colAction - colAmount - colRemaining

        fun drawHeader(page: UnicodePdfDocument.PdfPage): Float {
            var y = MARGIN
            y += drawWrapped(page, statement.appName, MARGIN, y, contentWidth, 10f, 0.3f, 0.3f, 0.3f)
            y += 6f
            y += drawWrapped(page, statement.title, MARGIN, y, contentWidth, 18f, 0f, 0f, 0f)
            y += 10f
            y += drawWrapped(page, statement.personLine, MARGIN, y, contentWidth, 13f, 0f, 0f, 0f)
            y += 4f
            y += drawWrapped(page, statement.dateLine, MARGIN, y, contentWidth, 11f, 0f, 0f, 0f)
            y += 12f
            statement.summaryLines.forEach { line ->
                y += drawWrapped(page, line, MARGIN, y, contentWidth, 11f, 0f, 0f, 0f)
                y += 3f
            }
            y += 8f
            y += drawWrapped(page, statement.privacyNote, MARGIN, y, contentWidth, 10f, 0.3f, 0.3f, 0.3f)
            y += 14f
            y += drawWrapped(page, statement.historyHeading, MARGIN, y, contentWidth, 13f, 0f, 0f, 0f)
            y += 8f
            return y
        }

        fun drawContinuationHeader(page: UnicodePdfDocument.PdfPage): Float {
            var y = MARGIN
            y += drawWrapped(page, statement.title, MARGIN, y, contentWidth, 13f, 0f, 0f, 0f)
            y += 4f
            y += drawWrapped(page, statement.personLine, MARGIN, y, contentWidth, 11f, 0f, 0f, 0f)
            y += 12f
            return y
        }

        fun drawTableHeader(page: UnicodePdfDocument.PdfPage, top: Float): Float {
            val height = 22f
            page.fillRect(MARGIN, top, contentWidth, height, 0.13f, 0.15f, 0.16f)
            var x = MARGIN + 4f
            val textY = top + 15f
            page.drawText(statement.columnDate, x, textY, 9f, 1f, 1f, 1f)
            x += colDate
            page.drawText(statement.columnAction, x, textY, 9f, 1f, 1f, 1f)
            x += colAction
            page.drawText(statement.columnAmount, x, textY, 9f, 1f, 1f, 1f)
            x += colAmount
            page.drawText(statement.columnRemaining, x, textY, 9f, 1f, 1f, 1f)
            x += colRemaining
            page.drawText(statement.columnNote, x, textY, 9f, 1f, 1f, 1f)
            return top + height
        }

        fun measureRow(row: FormattedDebtHistoryRow): Float {
            val heights = listOf(
                font.wrap(row.date, 9f, colDate - 8f).size,
                font.wrap(row.action, 9f, colAction - 8f).size,
                font.wrap(row.amount, 9f, colAmount - 8f).size,
                font.wrap(row.remaining, 9f, colRemaining - 8f).size,
                font.wrap(row.note.ifBlank { " " }, 9f, colNote - 8f).size,
            )
            return (heights.maxOrNull() ?: 1) * 12f + 10f
        }

        fun drawRow(
            page: UnicodePdfDocument.PdfPage,
            row: FormattedDebtHistoryRow,
            top: Float,
            pageNumber: Int,
        ): Float {
            val height = measureRow(row)
            if (pageNumber % 2 == 0 || ((top / height).toInt() % 2 == 0)) {
                page.fillRect(MARGIN, top, contentWidth, height, 0.96f, 0.96f, 0.97f)
            }
            var x = MARGIN + 4f
            drawCell(page, row.date, x, top + 12f, colDate - 8f)
            x += colDate
            drawCell(page, row.action, x, top + 12f, colAction - 8f)
            x += colAction
            drawCell(page, row.amount, x, top + 12f, colAmount - 8f)
            x += colAmount
            drawCell(page, row.remaining, x, top + 12f, colRemaining - 8f)
            x += colRemaining
            drawCell(page, row.note, x, top + 12f, colNote - 8f)
            page.drawLine(MARGIN, top + height, MARGIN + contentWidth, top + height)
            return top + height
        }

        fun drawFooter(page: UnicodePdfDocument.PdfPage, pageNumber: Int) {
            val pageText = String.format(statement.pageLabelTemplate, pageNumber)
            page.drawText(pageText, MARGIN, PAGE_HEIGHT - 18f, 10f, 0.3f, 0.3f, 0.3f)
        }

        fun drawWrapped(
            page: UnicodePdfDocument.PdfPage,
            text: String,
            x: Float,
            y: Float,
            width: Float,
            size: Float,
            r: Float,
            g: Float,
            b: Float,
        ): Float {
            val lines = font.wrap(text, size, width)
            var cursor = y + size
            lines.forEach { line ->
                page.drawText(line, x, cursor, size, r, g, b)
                cursor += size + 3f
            }
            return lines.size * (size + 3f)
        }

        private fun drawCell(
            page: UnicodePdfDocument.PdfPage,
            text: String,
            x: Float,
            baseline: Float,
            width: Float,
        ) {
            font.wrap(text, 9f, width).forEachIndexed { index, line ->
                page.drawText(line, x, baseline + index * 12f, 9f, 0f, 0f, 0f)
            }
        }
    }
}
