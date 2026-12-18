package com.example.money.domain.util

data class PhotoDraftInput(
    val id: Int,
    val selected: Boolean,
    val name: String,
    val amountText: String,
    val dateText: String,
    val phone: String,
)

data class PhotoDraftIssue(
    val id: Int,
    val nameUnsure: Boolean,
    val amountUnsure: Boolean,
)

data class PhotoDraftParseResult(
    val imported: List<ImportedDebt>,
    val issues: List<PhotoDraftIssue>,
)

/** Parses the rows the user kept in the photo review sheet. */
object DebtPhotoDrafts {
    fun parse(rows: List<PhotoDraftInput>, now: Long): PhotoDraftParseResult {
        val imported = mutableListOf<ImportedDebt>()
        val issues = mutableListOf<PhotoDraftIssue>()
        rows.filter { it.selected }.forEach { row ->
            val cents = DebtPhotoParser.parseAmount(row.amountText)
            val nameBlank = row.name.isBlank()
            if (cents == null || nameBlank) {
                issues += PhotoDraftIssue(
                    id = row.id,
                    nameUnsure = nameBlank,
                    amountUnsure = cents == null,
                )
            } else {
                imported += ImportedDebt(
                    name = row.name.trim(),
                    amountCents = cents,
                    dateDue = DebtPhotoParser.parseDue(row.dateText, now) ?: 0L,
                    phone = row.phone,
                )
            }
        }
        return PhotoDraftParseResult(imported, issues)
    }
}
