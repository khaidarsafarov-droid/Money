package com.example.money.ui.notes

import com.example.money.domain.model.FinanceNote
import com.example.money.domain.model.FinanceNoteLine
import com.example.money.domain.model.NoteKind
import com.example.money.domain.model.NoteMark
import com.example.money.domain.util.NoteCalculator

enum class NoteListFilter {
    ALL,
    FINANCIAL,
    TEXT,
    CLOSED,
}

data class NoteDebtDraft(
    val name: String,
    val amountCents: Long,
    val note: String,
)

internal fun filterNotes(
    notes: List<FinanceNote>,
    query: String,
    filter: NoteListFilter,
): List<FinanceNote> {
    val needle = query.trim()
    return notes.filter { note ->
        val matchesQuery = needle.isEmpty() ||
            note.title.contains(needle, ignoreCase = true) ||
            note.body.contains(needle, ignoreCase = true)
        val matchesFilter = when (filter) {
            NoteListFilter.ALL -> !note.closed
            NoteListFilter.FINANCIAL -> note.kind == NoteKind.FINANCIAL && !note.closed
            NoteListFilter.TEXT -> note.kind == NoteKind.TEXT && !note.closed
            NoteListFilter.CLOSED -> note.closed
        }
        matchesQuery && matchesFilter
    }
}

internal fun noteCanConvertToDebt(note: FinanceNote): Boolean =
    note.kind == NoteKind.FINANCIAL && note.mark == NoteMark.OWED && !note.closed

internal fun noteDebtDraft(
    note: FinanceNote,
    lines: List<FinanceNoteLine>,
): NoteDebtDraft? {
    if (!noteCanConvertToDebt(note)) return null
    val total = NoteCalculator.totalCents(lines.filter { it.noteId == note.id })
    if (total <= 0L) return null
    return NoteDebtDraft(
        name = note.title.trim().ifBlank { note.body.trim() },
        amountCents = total,
        note = note.body.trim(),
    )
}
