package com.example.money.export

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class TrueTypeFont(private val bytes: ByteArray) {
    val unitsPerEm: Int
    val ascent: Int
    val descent: Int
    val numGlyphs: Int
    private val numberOfHMetrics: Int
    private val cmap: Map<Int, Int>
    private val advances: IntArray

    init {
        val tables = readTables(bytes)
        val head = table(bytes, tables, "head")
        unitsPerEm = u16(head, 18)
        val hhea = table(bytes, tables, "hhea")
        ascent = s16(hhea, 4)
        descent = s16(hhea, 6)
        numberOfHMetrics = u16(hhea, 34)
        val maxp = table(bytes, tables, "maxp")
        numGlyphs = u16(maxp, 4)
        cmap = readCmap(table(bytes, tables, "cmap"))
        advances = readAdvances(table(bytes, tables, "hmtx"), numGlyphs, numberOfHMetrics)
    }

    fun glyphId(codePoint: Int): Int = cmap[codePoint] ?: 0

    fun advance(glyphId: Int): Int = advances[glyphId.coerceIn(0, advances.lastIndex)]

    fun width(text: String, fontSize: Float): Float {
        var total = 0
        text.forEachCodePoint { cp -> total += advance(glyphId(cp)) }
        return total * fontSize / unitsPerEm
    }

    fun wrap(text: String, fontSize: Float, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            if (paragraph.isEmpty()) {
                lines += ""
                return@forEach
            }
            var current = StringBuilder()
            paragraph.split(' ').forEach { word ->
                val pieces = if (width(word, fontSize) > maxWidth) splitLongWord(word, fontSize, maxWidth) else listOf(word)
                pieces.forEach { piece ->
                    val candidate = if (current.isEmpty()) piece else "$current $piece"
                    if (current.isEmpty() || width(candidate, fontSize) <= maxWidth) {
                        current = StringBuilder(candidate)
                    } else {
                        lines += current.toString()
                        current = StringBuilder(piece)
                    }
                }
            }
            if (current.isNotEmpty()) lines += current.toString()
        }
        return lines.ifEmpty { listOf("") }
    }

    fun glyphBytes(): ByteArray = bytes

    private fun splitLongWord(word: String, fontSize: Float, maxWidth: Float): List<String> {
        val parts = mutableListOf<String>()
        var current = StringBuilder()
        word.forEach { ch ->
            val candidate = current.toString() + ch
            if (current.isNotEmpty() && width(candidate, fontSize) > maxWidth) {
                parts += current.toString()
                current = StringBuilder().append(ch)
            } else {
                current.append(ch)
            }
        }
        if (current.isNotEmpty()) parts += current.toString()
        return parts.ifEmpty { listOf(word) }
    }

    companion object {
        private fun readTables(bytes: ByteArray): Map<String, Pair<Int, Int>> {
            val numTables = u16(bytes, 4)
            val tables = mutableMapOf<String, Pair<Int, Int>>()
            repeat(numTables) { index ->
                val offset = 12 + index * 16
                val tag = String(bytes, offset, 4, Charsets.US_ASCII)
                val tableOffset = i32(bytes, offset + 8)
                val length = i32(bytes, offset + 12)
                tables[tag] = tableOffset to length
            }
            return tables
        }

        private fun table(bytes: ByteArray, tables: Map<String, Pair<Int, Int>>, tag: String): ByteArray {
            val (offset, length) = tables.getValue(tag)
            return bytes.copyOfRange(offset, offset + length)
        }

        private fun readCmap(cmap: ByteArray): Map<Int, Int> {
            val numTables = u16(cmap, 2)
            var chosenOffset = -1
            var chosenFormat = -1
            repeat(numTables) { index ->
                val rec = 4 + index * 8
                val platform = u16(cmap, rec)
                val encoding = u16(cmap, rec + 2)
                val offset = i32(cmap, rec + 4)
                val format = u16(cmap, offset)
                val unicode = (platform == 3 && (encoding == 1 || encoding == 10)) || platform == 0
                if (unicode && (format == 12 || (format == 4 && chosenFormat != 12))) {
                    chosenOffset = offset
                    chosenFormat = format
                }
            }
            require(chosenOffset >= 0) { "TrueType font is missing a Unicode cmap" }
            return if (chosenFormat == 12) readCmap12(cmap, chosenOffset) else readCmap4(cmap, chosenOffset)
        }

        private fun readCmap4(cmap: ByteArray, offset: Int): Map<Int, Int> {
            val segCount = u16(cmap, offset + 6) / 2
            val endCodes = offset + 14
            val startCodes = endCodes + 2 + segCount * 2
            val deltas = startCodes + segCount * 2
            val rangeOffsets = deltas + segCount * 2
            val map = mutableMapOf<Int, Int>()
            repeat(segCount) { i ->
                val end = u16(cmap, endCodes + i * 2)
                val start = u16(cmap, startCodes + i * 2)
                val delta = u16(cmap, deltas + i * 2)
                val rangeOffset = u16(cmap, rangeOffsets + i * 2)
                for (cp in start..end) {
                    val glyph = if (rangeOffset == 0) {
                        (cp + delta) and 0xFFFF
                    } else {
                        val glyphOffset = rangeOffsets + i * 2 + rangeOffset + (cp - start) * 2
                        val raw = u16(cmap, glyphOffset)
                        if (raw == 0) 0 else (raw + delta) and 0xFFFF
                    }
                    if (glyph != 0) map[cp] = glyph
                }
            }
            return map
        }

        private fun readCmap12(cmap: ByteArray, offset: Int): Map<Int, Int> {
            val groups = i32(cmap, offset + 12)
            val map = mutableMapOf<Int, Int>()
            repeat(groups) { i ->
                val group = offset + 16 + i * 12
                val start = i32(cmap, group)
                val end = i32(cmap, group + 4)
                val startGlyph = i32(cmap, group + 8)
                for (cp in start..end) {
                    map[cp] = startGlyph + (cp - start)
                }
            }
            return map
        }

        private fun readAdvances(hmtx: ByteArray, numGlyphs: Int, numberOfHMetrics: Int): IntArray {
            val advances = IntArray(numGlyphs)
            var last = 0
            repeat(numGlyphs) { glyph ->
                if (glyph < numberOfHMetrics) {
                    last = u16(hmtx, glyph * 4)
                }
                advances[glyph] = last
            }
            return advances
        }

        private fun u16(bytes: ByteArray, offset: Int): Int =
            ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.BIG_ENDIAN).short.toInt() and 0xFFFF

        private fun s16(bytes: ByteArray, offset: Int): Int =
            ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.BIG_ENDIAN).short.toInt()

        private fun i32(bytes: ByteArray, offset: Int): Int =
            ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.BIG_ENDIAN).int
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
