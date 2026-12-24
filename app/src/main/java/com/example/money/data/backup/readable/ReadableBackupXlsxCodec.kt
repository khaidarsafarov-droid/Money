package com.example.money.data.backup.readable

import com.example.money.domain.backup.BackupBundle
import com.example.money.domain.backup.BackupFormatException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node

object ReadableBackupXlsxCodec {
    private const val RESTORE_SHEET = "Восстановление"
    private const val CHUNK_SIZE = 30_000
    private val MONEY_PATTERN = Regex("""-?\d+\.\d{2}""")

    fun encode(bundle: BackupBundle): ByteArray {
        val sheets = listOf(
            debtsSheet(bundle),
            paymentsSheet(bundle),
            goalsSheet(bundle),
            contactsSheet(bundle),
            restoreSheet(bundle),
        )
        return writeWorkbook(sheets)
    }

    fun decode(bytes: ByteArray): BackupBundle {
        if (bytes.size < 4 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte()) {
            throw BackupFormatException("Excel backup is not a valid workbook")
        }
        val files = unzip(bytes)
        val restoreText = readRestoreSheet(files)
            ?: throw BackupFormatException("Excel backup is missing the restore sheet")
        val json = if (restoreText.contains(ReadableBackupPayload.BEGIN_MARKER)) {
            ReadableBackupPayload.extractRestoreJson(restoreText)
        } else {
            restoreText.trim()
        }
        return ReadableBackupPayload.decodeJson(json)
    }

    private fun debtsSheet(bundle: BackupBundle): SheetData =
        SheetData(
            name = "Долги",
            rows = buildList {
                add(
                    listOf(
                        "Имя",
                        "Направление",
                        "Сумма",
                        "Оплачено",
                        "Остаток",
                        "Валюта",
                        "Статус",
                        "Выдано",
                        "Срок",
                        "Телефон",
                        "Почта",
                        "Комментарий",
                    ),
                )
                bundle.debtors.forEach { debtor ->
                    add(
                        listOf(
                            debtor.name,
                            ReadableBackupHumanText.debtDirection(debtor),
                            moneyNumber(debtor.targetAmountCents),
                            moneyNumber(debtor.currentAmountCents),
                            moneyNumber(ReadableBackupHumanText.remainingCents(debtor)),
                            debtor.currency,
                            debtor.status,
                            ReadableBackupHumanText.formatDate(debtor.dateGivenEpochMillis),
                            ReadableBackupHumanText.formatDate(debtor.dateDueEpochMillis),
                            debtor.phone,
                            debtor.email,
                            debtor.note,
                        ),
                    )
                }
            },
        )

    private fun paymentsSheet(bundle: BackupBundle): SheetData {
        val names = bundle.debtors.associate { it.syncId to it.name }
        return SheetData(
            name = "История платежей",
            rows = buildList {
                add(listOf("Дата", "Человек", "Тип", "Сумма", "Валюта", "Комментарий"))
                bundle.debtAdvances.forEach { advance ->
                    add(
                        listOf(
                            ReadableBackupHumanText.formatDate(advance.givenAtEpochMillis),
                            names[advance.debtorSyncId].orEmpty(),
                            "Добавлено к долгу",
                            moneyNumber(advance.amountCents),
                            advance.currency,
                            advance.note,
                        ),
                    )
                }
                bundle.debtPayments.forEach { payment ->
                    add(
                        listOf(
                            ReadableBackupHumanText.formatDate(payment.paidAtEpochMillis),
                            names[payment.debtorSyncId].orEmpty(),
                            "Платёж",
                            moneyNumber(payment.amountCents),
                            payment.currency,
                            "",
                        ),
                    )
                }
            },
        )
    }

    private fun goalsSheet(bundle: BackupBundle): SheetData =
        SheetData(
            name = "Цели",
            rows = buildList {
                add(listOf("Название", "Накоплено", "Цель", "Валюта", "Срок"))
                bundle.goals.forEach { goal ->
                    add(
                        listOf(
                            goal.name,
                            moneyNumber(goal.currentAmountCents),
                            moneyNumber(goal.targetAmountCents),
                            goal.currency,
                            goal.deadlineEpochMillis?.let(ReadableBackupHumanText::formatDate).orEmpty(),
                        ),
                    )
                }
            },
        )

    private fun contactsSheet(bundle: BackupBundle): SheetData =
        SheetData(
            name = "Контакты",
            rows = buildList {
                add(listOf("Имя", "Телефон", "Почта", "Компания", "Комментарий"))
                bundle.clients.filterNot { it.deleted }.forEach { client ->
                    add(
                        listOf(
                            client.name,
                            client.phone,
                            client.email.orEmpty(),
                            client.company,
                            client.note,
                        ),
                    )
                }
                bundle.debtors.forEach { debtor ->
                    if (debtor.phone.isNotBlank() || debtor.email.isNotBlank()) {
                        add(listOf(debtor.name, debtor.phone, debtor.email, "", debtor.note))
                    }
                }
            },
        )

    private fun restoreSheet(bundle: BackupBundle): SheetData {
        val payload = ReadableBackupPayload.wrapRestoreBlock(ReadableBackupPayload.encodeJson(bundle))
        return SheetData(
            name = RESTORE_SHEET,
            rows = buildList {
                add(listOf("Служебные данные для восстановления. Не изменяйте этот лист."))
                payload.chunked(CHUNK_SIZE).forEach { chunk -> add(listOf(chunk)) }
            },
        )
    }

    private fun moneyNumber(cents: Long): String =
        String.format(java.util.Locale.US, "%.2f", cents / 100.0)

    private fun writeWorkbook(sheets: List<SheetData>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putUtf8("[Content_Types].xml", contentTypes(sheets.size))
            zip.putUtf8("_rels/.rels", rootRels())
            zip.putUtf8("xl/workbook.xml", workbookXml(sheets))
            zip.putUtf8("xl/_rels/workbook.xml.rels", workbookRels(sheets.size))
            sheets.forEachIndexed { index, sheet ->
                zip.putUtf8("xl/worksheets/sheet${index + 1}.xml", worksheetXml(sheet.rows))
            }
        }
        return output.toByteArray()
    }

    private fun contentTypes(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        repeat(sheetCount) { index ->
            append(
                """<Override PartName="/xl/worksheets/sheet${index + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""",
            )
        }
        append("</Types>")
    }

    private fun rootRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(sheets: List<SheetData>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """)
        append("""xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { index, sheet ->
            append(
                """<sheet name="${xmlEscape(sheet.name)}" sheetId="${index + 1}" r:id="rId${index + 1}"/>""",
            )
        }
        append("</sheets></workbook>")
    }

    private fun workbookRels(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        repeat(sheetCount) { index ->
            append(
                """<Relationship Id="rId${index + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${index + 1}.xml"/>""",
            )
        }
        append("</Relationships>")
    }

    private fun worksheetXml(rows: List<List<String>>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rowIndex, cells ->
            val rowNumber = rowIndex + 1
            append("""<row r="$rowNumber">""")
            cells.forEachIndexed { columnIndex, value ->
                val ref = cellRef(columnIndex, rowNumber)
                if (MONEY_PATTERN.matches(value)) {
                    append("""<c r="$ref"><v>$value</v></c>""")
                } else {
                    append("""<c r="$ref" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(value)}</t></is></c>""")
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val files = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    files[entry.name.trimStart('/')] = zip.readBytes()
                }
            }
        }
        return files
    }

    private fun readRestoreSheet(files: Map<String, ByteArray>): String? {
        val workbook = files["xl/workbook.xml"] ?: return null
        val rels = files["xl/_rels/workbook.xml.rels"] ?: return null
        val sheets = parseWorkbookSheets(workbook)
        val targets = parseRelationships(rels)
        val restore = sheets.firstOrNull { it.name == RESTORE_SHEET } ?: sheets.lastOrNull() ?: return null
        val target = targets[restore.relId] ?: return null
        val path = if (target.startsWith("xl/")) target else "xl/${target.trimStart('/')}"
        val sheetXml = files[path] ?: files[target] ?: return null
        val shared = files["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        return parseSheetRows(sheetXml, shared)
            .drop(1)
            .joinToString(separator = "") { row -> row.firstOrNull().orEmpty() }
    }

    private fun parseWorkbookSheets(xml: ByteArray): List<WorkbookSheet> {
        val document = parseXml(xml)
        val nodes = document.getElementsByTagName("sheet")
        return buildList {
            for (index in 0 until nodes.length) {
                val element = nodes.item(index) as? Element ?: continue
                add(
                    WorkbookSheet(
                        name = element.getAttribute("name"),
                        relId = element.getAttribute("r:id").ifBlank { element.getAttribute("id") },
                    ),
                )
            }
        }
    }

    private fun parseRelationships(xml: ByteArray): Map<String, String> {
        val document = parseXml(xml)
        val nodes = document.getElementsByTagName("Relationship")
        return buildMap {
            for (index in 0 until nodes.length) {
                val element = nodes.item(index) as? Element ?: continue
                put(element.getAttribute("Id"), element.getAttribute("Target"))
            }
        }
    }

    private fun parseSharedStrings(xml: ByteArray): List<String> {
        val document = parseXml(xml)
        val nodes = document.getElementsByTagName("si")
        return buildList {
            for (index in 0 until nodes.length) {
                add(textContent(nodes.item(index)))
            }
        }
    }

    private fun parseSheetRows(xml: ByteArray, shared: List<String>): List<List<String>> {
        val document = parseXml(xml)
        val rows = document.getElementsByTagName("row")
        return buildList {
            for (rowIndex in 0 until rows.length) {
                val row = rows.item(rowIndex) as? Element ?: continue
                val cells = row.getElementsByTagName("c")
                val values = mutableListOf<String>()
                for (cellIndex in 0 until cells.length) {
                    val cell = cells.item(cellIndex) as? Element ?: continue
                    values += cellValue(cell, shared)
                }
                add(values)
            }
        }
    }

    private fun cellValue(cell: Element, shared: List<String>): String {
        val type = cell.getAttribute("t")
        return when (type) {
            "s" -> {
                val index = childText(cell, "v").toIntOrNull() ?: return ""
                shared.getOrElse(index) { "" }
            }
            "inlineStr" -> childText(cell, "t")
            else -> childText(cell, "v").ifBlank { childText(cell, "t") }
        }
    }

    private fun childText(element: Element, tag: String): String {
        val nodes = element.getElementsByTagName(tag)
        return if (nodes.length == 0) "" else textContent(nodes.item(0))
    }

    private fun textContent(node: Node?): String = node?.textContent.orEmpty()

    private fun parseXml(xml: ByteArray) =
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
        }.newDocumentBuilder().parse(ByteArrayInputStream(xml))

    private fun cellRef(columnIndex: Int, rowNumber: Int): String {
        var index = columnIndex
        val letters = StringBuilder()
        while (index >= 0) {
            letters.insert(0, ('A'.code + (index % 26)).toChar())
            index = index / 26 - 1
        }
        return "$letters$rowNumber"
    }

    private fun xmlEscape(value: String): String = buildString(value.length) {
        value.forEach { char ->
            when (char) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (char.code >= 0x20 || char == '\n' || char == '\t' || char == '\r') append(char)
            }
        }
    }

    private fun ZipOutputStream.putUtf8(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private data class SheetData(
        val name: String,
        val rows: List<List<String>>,
    )

    private data class WorkbookSheet(
        val name: String,
        val relId: String,
    )
}
