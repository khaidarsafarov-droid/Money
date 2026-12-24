package com.example.money.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.money.domain.model.FinanceNote
import com.example.money.domain.model.FinanceNoteLine
import com.example.money.domain.model.NoteKind
import com.example.money.domain.model.NoteMark
import com.example.money.domain.repository.NoteRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val TEXT_SAVE_DELAY_MS = 500L
private const val DELETE_UNDO_MS = 5_000L

private data class NoteTextDraft(
    val title: String,
    val body: String,
    val base: FinanceNote,
)

@OptIn(FlowPreview::class)
class NoteViewModel(
    private val noteRepository: NoteRepository,
    private val saveScope: CoroutineScope? = null,
    private val premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
) : ViewModel() {

    private val _accessEvents = kotlinx.coroutines.flow.MutableSharedFlow<com.example.money.domain.premium.AccessDecision>(
        extraBufferCapacity = 4,
    )
    val accessEvents = _accessEvents

    val notes: StateFlow<List<FinanceNote>> = noteRepository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lines: StateFlow<List<FinanceNoteLine>> = noteRepository.observeLines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val textDrafts = MutableStateFlow<Map<Long, NoteTextDraft>>(emptyMap())
    private val hiddenNoteIds = MutableStateFlow<Set<Long>>(emptySet())
    private val hiddenLineIds = MutableStateFlow<Set<Long>>(emptySet())
    private val pendingNoteDeletes = mutableMapOf<Long, Job>()
    private val pendingLineDeletes = mutableMapOf<Long, Job>()

    val visibleNotes: StateFlow<List<FinanceNote>> = combine(notes, hiddenNoteIds) { rows, hidden ->
        rows.filter { it.id !in hidden }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val visibleLines: StateFlow<List<FinanceNoteLine>> = combine(lines, hiddenLineIds) { rows, hidden ->
        rows.filter { it.id !in hidden }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            textDrafts.debounce(TEXT_SAVE_DELAY_MS).collect { drafts ->
                flushDrafts(drafts)
            }
        }
    }

    fun onTitleChange(note: FinanceNote, title: String) {
        stageDraft(note, title = title, body = textDrafts.value[note.id]?.body ?: note.body)
    }

    fun onBodyChange(note: FinanceNote, body: String) {
        stageDraft(note, title = textDrafts.value[note.id]?.title ?: note.title, body = body)
    }

    fun hasUnsavedDraft(noteId: Long): Boolean = textDrafts.value.containsKey(noteId)

    fun flushDraft(note: FinanceNote, title: String, body: String) {
        stageDraft(note, title, body)
        val draft = textDrafts.value[note.id] ?: return
        (saveScope ?: viewModelScope).launch { flushDrafts(mapOf(note.id to draft)) }
    }

    override fun onCleared() {
        val pending = textDrafts.value
        val targetScope = saveScope ?: return
        if (pending.isEmpty()) return
        targetScope.launch {
            pending.forEach { (_, draft) ->
                val nextTitle = draft.title.trim().ifBlank { draft.base.title }
                if (nextTitle != draft.base.title || draft.body != draft.base.body) {
                    noteRepository.updateNote(draft.base.copy(title = nextTitle, body = draft.body))
                }
            }
        }
    }

    private fun stageDraft(note: FinanceNote, title: String, body: String) {
        if (title == note.title && body == note.body) {
            textDrafts.update { current -> current - note.id }
            return
        }
        textDrafts.update { current ->
            current + (note.id to NoteTextDraft(title = title, body = body, base = current[note.id]?.base ?: note))
        }
    }

    private suspend fun flushDrafts(drafts: Map<Long, NoteTextDraft>) {
        drafts.forEach { (noteId, draft) ->
            val latest = textDrafts.value[noteId] ?: return@forEach
            if (latest != draft) return@forEach
            val nextTitle = latest.title.trim().ifBlank { latest.base.title }
            if (nextTitle != latest.base.title || latest.body != latest.base.body) {
                noteRepository.updateNote(latest.base.copy(title = nextTitle, body = latest.body))
            }
            textDrafts.update { current ->
                if (current[noteId] == latest) current - noteId else current
            }
        }
    }

    fun addNote(title: String, kind: NoteKind, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val gate = premiumFeatureGate
            if (gate != null) {
                val decision = gate.canCreateNote(notes.value.size)
                if (decision is com.example.money.domain.premium.AccessDecision.RequiresPremium) {
                    _accessEvents.emit(decision)
                    return@launch
                }
            }
            val id = noteRepository.addNote(title, kind)
            onCreated(id)
        }
    }

    fun updateNote(note: FinanceNote) {
        viewModelScope.launch { noteRepository.updateNote(note) }
    }

    fun setMark(note: FinanceNote, mark: NoteMark) {
        val next = if (note.mark == mark) NoteMark.NONE else mark
        updateNote(note.copy(mark = next))
    }

    fun setClosed(note: FinanceNote, closed: Boolean) {
        updateNote(note.copy(closed = closed))
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { noteRepository.deleteNote(id) }
    }

    fun scheduleDeleteNote(id: Long) {
        hiddenNoteIds.update { it + id }
        pendingNoteDeletes.remove(id)?.cancel()
        pendingNoteDeletes[id] = viewModelScope.launch {
            delay(DELETE_UNDO_MS)
            noteRepository.deleteNote(id)
            hiddenNoteIds.update { it - id }
            pendingNoteDeletes.remove(id)
        }
    }

    fun undoDeleteNote(id: Long) {
        pendingNoteDeletes.remove(id)?.cancel()
        hiddenNoteIds.update { it - id }
    }

    fun scheduleDeleteLine(noteId: Long, lineId: Long) {
        hiddenLineIds.update { it + lineId }
        pendingLineDeletes.remove(lineId)?.cancel()
        pendingLineDeletes[lineId] = viewModelScope.launch {
            delay(DELETE_UNDO_MS)
            noteRepository.deleteLine(noteId, lineId)
            hiddenLineIds.update { it - lineId }
            pendingLineDeletes.remove(lineId)
        }
    }

    fun undoDeleteLine(lineId: Long) {
        pendingLineDeletes.remove(lineId)?.cancel()
        hiddenLineIds.update { it - lineId }
    }

    fun addLine(
        noteId: Long,
        label: String,
        amountCents: Long,
        occurredAt: Long = System.currentTimeMillis(),
    ) {
        viewModelScope.launch { noteRepository.addLine(noteId, label, amountCents, occurredAt) }
    }

    fun updateLine(line: FinanceNoteLine) {
        viewModelScope.launch { noteRepository.updateLine(line) }
    }

    fun deleteLine(noteId: Long, lineId: Long) {
        viewModelScope.launch { noteRepository.deleteLine(noteId, lineId) }
    }

    class Factory(
        private val noteRepository: NoteRepository,
        private val saveScope: CoroutineScope,
        private val premiumFeatureGate: com.example.money.domain.premium.PremiumFeatureGate? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoteViewModel(noteRepository, saveScope, premiumFeatureGate) as T
        }
    }
}
