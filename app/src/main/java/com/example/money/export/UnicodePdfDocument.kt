package com.example.money.export

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale

internal class UnicodePdfDocument(
    private val font: TrueTypeFont,
    private val pageWidth: Int,
    private val pageHeight: Int,
) {
    private val pages = mutableListOf<PdfPage>()
    private var current: PdfPage? = null

    fun startPage(): PdfPage {
        check(current == null) { "Current page not finished" }
        return PdfPage(pageHeight).also { current = it }
    }

    fun finishPage(page: PdfPage) {
        check(current === page) { "Invalid page" }
        pages += page
        current = null
    }

    fun writeTo(file: File) {
        check(current == null) { "Current page not finished" }
        file.parentFile?.mkdirs()
        file.writeBytes(build())
    }

    val pageCount: Int get() = pages.size

    private fun build(): ByteArray {
        val objects = mutableListOf<ByteArray>()
        fun add(body: ByteArray): Int {
            objects += body
            return objects.size
        }

        val catalogId = add(ByteArray(0))
        val pagesId = add(ByteArray(0))
        val fontFileId = add(streamObject(font.glyphBytes()))
        val descriptorId = add(
            """
            << /Type /FontDescriptor /FontName /Onest /Flags 32 /FontBBox [-200 -300 1200 1000]
            /ItalicAngle 0 /Ascent ${scale(font.ascent)} /Descent ${scale(font.descent)}
            /CapHeight ${scale(font.ascent)} /StemV 80 /FontFile2 $fontFileId 0 R >>
            """.trimIndent().toByteArray(),
        )
        val widths = (0 until font.numGlyphs).joinToString(" ") { scale(font.advance(it)).toString() }
        val cidFontId = add(
            """
            << /Type /Font /Subtype /CIDFontType2 /BaseFont /Onest
            /CIDSystemInfo << /Registry (Adobe) /Ordering (Identity) /Supplement 0 >>
            /FontDescriptor $descriptorId 0 R /DW 500 /W [0 [$widths]] /CIDToGIDMap /Identity >>
            """.trimIndent().toByteArray(),
        )
        val toUnicodeId = add(streamObject(toUnicodeCmap().toByteArray()))
        val type0Id = add(
            """
            << /Type /Font /Subtype /Type0 /BaseFont /Onest /Encoding /Identity-H
            /DescendantFonts [$cidFontId 0 R] /ToUnicode $toUnicodeId 0 R >>
            """.trimIndent().toByteArray(),
        )

        val pageIds = pages.map { page ->
            val contentId = add(streamObject(page.content.toString().toByteArray(Charsets.US_ASCII)))
            add(
                """
                << /Type /Page /Parent $pagesId 0 R /MediaBox [0 0 $pageWidth $pageHeight]
                /Contents $contentId 0 R /Resources << /Font << /F1 $type0Id 0 R >> >> >>
                """.trimIndent().toByteArray(),
            )
        }

        objects[catalogId - 1] = "<< /Type /Catalog /Pages $pagesId 0 R >>".toByteArray()
        objects[pagesId - 1] =
            "<< /Type /Pages /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] /Count ${pageIds.size} >>".toByteArray()

        val output = ByteArrayOutputStream()
        output.write("%PDF-1.4\n".toByteArray())
        val offsets = mutableListOf(0)
        objects.forEachIndexed { index, body ->
            offsets += output.size()
            output.write("${index + 1} 0 obj\n".toByteArray())
            output.write(body)
            output.write("\nendobj\n".toByteArray())
        }
        val xref = output.size()
        output.write("xref\n0 ${objects.size + 1}\n".toByteArray())
        output.write("0000000000 65535 f \n".toByteArray())
        offsets.drop(1).forEach { offset ->
            output.write(String.format(Locale.US, "%010d 00000 n \n", offset).toByteArray())
        }
        output.write(
            "trailer\n<< /Size ${objects.size + 1} /Root $catalogId 0 R >>\nstartxref\n$xref\n%%EOF\n".toByteArray(),
        )
        return output.toByteArray()
    }

    private fun scale(value: Int): Int = (value * 1000f / font.unitsPerEm).toInt()

    private fun toUnicodeCmap(): String {
        val entries = mutableListOf<String>()
        // Build reverse map lazily from BMP characters commonly used in statements.
        for (cp in 0x20..0x04FF) {
            val gid = font.glyphId(cp)
            if (gid != 0) {
                entries += String.format(Locale.US, "<%04X> <%04X>", gid, cp)
            }
        }
        return buildString {
            append("/CIDInit /ProcSet findresource begin\n12 dict begin\nbegincmap\n")
            append("/CIDSystemInfo << /Registry (Adobe) /Ordering (UCS) /Supplement 0 >> def\n")
            append("/CMapName /Adobe-Identity-UCS def\n/CMapType 2 def\n")
            append("1 begincodespacerange\n<0000> <FFFF>\nendcodespacerange\n")
            entries.chunked(100).forEach { chunk ->
                append("${chunk.size} beginbfchar\n")
                chunk.forEach { append(it).append('\n') }
                append("endbfchar\n")
            }
            append("endcmap\nCMapName currentdict /CMap defineresource pop\nend\nend\n")
        }
    }

    private fun streamObject(data: ByteArray): ByteArray {
        val header = "<< /Length ${data.size} >>\nstream\n".toByteArray()
        val footer = "\nendstream".toByteArray()
        return header + data + footer
    }

    inner class PdfPage(
        private val height: Int,
    ) {
        val content = StringBuilder()

        fun fillRect(x: Float, y: Float, w: Float, h: Float, r: Float, g: Float, b: Float) {
            content.append(
                String.format(
                    Locale.US,
                    "q %.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f Q\n",
                    r, g, b, x, height - y - h, w, h,
                ),
            )
        }

        fun drawLine(x1: Float, y1: Float, x2: Float, y2: Float) {
            content.append(
                String.format(
                    Locale.US,
                    "q 0.75 0.75 0.75 RG 0.8 w %.2f %.2f m %.2f %.2f l S Q\n",
                    x1, height - y1, x2, height - y2,
                ),
            )
        }

        fun drawText(text: String, x: Float, y: Float, fontSize: Float, r: Float, g: Float, b: Float) {
            if (text.isEmpty()) return
            val hex = buildString {
                text.forEachCodePoint { cp ->
                    append(String.format(Locale.US, "%04X", font.glyphId(cp)))
                }
            }
            content.append(
                String.format(
                    Locale.US,
                    "BT /F1 %.2f Tf %.3f %.3f %.3f rg %.2f %.2f Td <%s> Tj ET\n",
                    fontSize, r, g, b, x, height - y, hex,
                ),
            )
        }
    }
}

private inline fun String.forEachCodePoint(action: (Int) -> Unit) {
    var index = 0
    while (index < length) {
        val cp = codePointAt(index)
        action(cp)
        index += Character.charCount(cp)
    }
}
