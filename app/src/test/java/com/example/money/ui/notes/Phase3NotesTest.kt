package com.example.money.ui.notes

import com.example.money.domain.model.FinanceNote
import com.example.money.domain.model.FinanceNoteLine
import com.example.money.domain.model.NoteKind
import com.example.money.domain.model.NoteMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3NotesTest {

    @Test
    fun searchAndFiltersKeepMatchingNotes() {
        val notes = listOf(
            note(1, "Аренда", NoteKind.FINANCIAL, closed = false),
            note(2, "Список", NoteKind.TEXT, closed = false),
            note(3, "Старое", NoteKind.TEXT, closed = true),
        )
        assertEquals(listOf(1L, 2L), filterNotes(notes, "", NoteListFilter.ALL).map { it.id })
        assertEquals(listOf(1L), filterNotes(notes, "арен", NoteListFilter.FINANCIAL).map { it.id })
        assertEquals(listOf(3L), filterNotes(notes, "", NoteListFilter.CLOSED).map { it.id })
    }

    @Test
    fun owedFinancialNoteConvertsToDebtDraft() {
        val note = note(4, "Иван", NoteKind.FINANCIAL, mark = NoteMark.OWED)
        val lines = listOf(FinanceNoteLine(id = 1, noteId = 4, label = "Займ", amountCents = 1500))
        assertTrue(noteCanConvertToDebt(note))
        assertEquals(NoteDebtDraft("Иван", 1500, ""), noteDebtDraft(note, lines))
        assertFalse(noteCanConvertToDebt(note.copy(mark = NoteMark.PAID)))
        assertNull(noteDebtDraft(note.copy(kind = NoteKind.TEXT), lines))
    }

    private fun note(
        id: Long,
        title: String,
        kind: NoteKind,
        closed: Boolean = false,
        mark: NoteMark = NoteMark.NONE,
    ) = FinanceNote(
        id = id,
        title = title,
        kind = kind,
        closed = closed,
        mark = mark,
    )
}
