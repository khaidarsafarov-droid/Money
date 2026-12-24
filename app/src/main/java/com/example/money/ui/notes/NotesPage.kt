package com.example.money.ui.notes

import com.example.money.ui.motion.MoneyLiquidSwitcher
import com.example.money.ui.motion.SearchResultMotion
import com.example.money.ui.motion.listEntrance
import com.example.money.ui.motion.moneyPredictiveBack
import com.example.money.ui.motion.moneyValidationShake
import com.example.money.ui.motion.pressScale
import com.example.money.ui.motion.rememberListEntrance
import com.example.money.ui.motion.rememberValidationShake
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.FilterChip
import com.example.money.ui.components.MoneyFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.domain.model.FinanceNote
import com.example.money.domain.model.FinanceNoteLine
import com.example.money.domain.model.NoteKind
import com.example.money.domain.model.NoteMark
import com.example.money.domain.util.NoteCalculator
import com.example.money.ui.components.centsToInput
import com.example.money.ui.components.DatePickerField
import com.example.money.ui.components.EmptyIllustration
import com.example.money.ui.components.EmptyStateMessage
import com.example.money.ui.components.MoneyButton
import com.example.money.ui.components.MoneyDialog
import com.example.money.ui.components.MoneyTextField
import com.example.money.ui.components.bringIntoViewOnFocus
import com.example.money.ui.theme.MoneySpacing
import com.example.money.domain.util.Formatters
import com.example.money.ui.util.InputValidators

@Composable
fun NoteFormDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, kind: NoteKind) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(NoteKind.TEXT) }
    var titleError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val shake = rememberValidationShake()
    val haptic = rememberMoneyHaptic()

    MoneyDialog(
        title = stringResource(R.string.note_add_title),
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.goal_add_confirm),
        onConfirm = {
            titleError = InputValidators.validateName(title)?.let(context::getString)
            if (titleError != null) {
                shake.shake()
                return@MoneyDialog
            }
            haptic(MoneyHaptic.Confirm)
            onConfirm(title.trim(), kind)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text(stringResource(R.string.note_title_label)) },
                isError = titleError != null,
                supportingText = titleError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus()
                    .moneyValidationShake(shake.trigger),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoneyFilterChip(
                    selected = kind == NoteKind.TEXT,
                    onClick = { kind = NoteKind.TEXT },
                    label = { Text(stringResource(R.string.note_kind_text)) },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = kind == NoteKind.TEXT,
                        borderColor = MaterialTheme.colorScheme.outline,
                    ),
                )
                MoneyFilterChip(
                    selected = kind == NoteKind.FINANCIAL,
                    onClick = { kind = NoteKind.FINANCIAL },
                    label = { Text(stringResource(R.string.note_kind_financial)) },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = kind == NoteKind.FINANCIAL,
                        borderColor = MaterialTheme.colorScheme.outline,
                    ),
                )
            }
        }
    }
}

@Composable
fun NotesPage(
    notes: List<FinanceNote>,
    lines: List<FinanceNoteLine>,
    openNoteId: Long?,
    onOpenNote: (Long) -> Unit,
    onCloseNote: () -> Unit,
    onUpdateNote: (FinanceNote) -> Unit,
    onSetMark: (FinanceNote, NoteMark) -> Unit,
    onSetClosed: (FinanceNote, Boolean) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onAddLine: (Long, String, Long, Long) -> Unit,
    onUpdateLine: (FinanceNoteLine) -> Unit,
    onDeleteLine: (Long, Long) -> Unit,
    onConvertToDebt: (FinanceNote, Long) -> Unit = { _, _ -> },
    hideAmounts: Boolean = false,
    onNoteTitleChange: (FinanceNote, String) -> Unit = { _, _ -> },
    onNoteBodyChange: (FinanceNote, String) -> Unit = { _, _ -> },
    onFlushNoteDraft: (FinanceNote, String, String) -> Unit = { note, title, body ->
        persistText(note, title, body, onUpdateNote)
    },
    noteDraftBlocksRemote: (Long) -> Boolean = { false },
    modifier: Modifier = Modifier,
) {
    val openNote = notes.firstOrNull { it.id == openNoteId }
    if (openNote == null) {
        NotesList(
            notes = notes,
            lines = lines,
            onOpenNote = onOpenNote,
            onSetClosed = onSetClosed,
            onDeleteNote = onDeleteNote,
            onConvertToDebt = onConvertToDebt,
            hideAmounts = hideAmounts,
            modifier = modifier,
        )
    } else {
        NoteEditor(
            note = openNote,
            lines = lines.filter { it.noteId == openNote.id },
            hideAmounts = hideAmounts,
            onBack = onCloseNote,
            onUpdateNote = onUpdateNote,
            onSetMark = { onSetMark(openNote, it) },
            onSetClosed = { onSetClosed(openNote, it) },
            onDeleteNote = {
                onDeleteNote(openNote.id)
                onCloseNote()
            },
            onAddLine = { label, cents, occurredAt -> onAddLine(openNote.id, label, cents, occurredAt) },
            onUpdateLine = onUpdateLine,
            onDeleteLine = { lineId -> onDeleteLine(openNote.id, lineId) },
            onConvertToDebt = {
                val total = NoteCalculator.totalCents(lines.filter { it.noteId == openNote.id })
                onConvertToDebt(openNote, total)
            },
            onNoteTitleChange = { title -> onNoteTitleChange(openNote, title) },
            onNoteBodyChange = { body -> onNoteBodyChange(openNote, body) },
            onFlushNoteDraft = { title, body -> onFlushNoteDraft(openNote, title, body) },
            noteDraftBlocksRemote = { noteDraftBlocksRemote(openNote.id) },
            modifier = modifier,
        )
    }
}

@Composable
private fun NotesList(
    notes: List<FinanceNote>,
    lines: List<FinanceNoteLine>,
    onOpenNote: (Long) -> Unit,
    onSetClosed: (FinanceNote, Boolean) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onConvertToDebt: (FinanceNote, Long) -> Unit,
    hideAmounts: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NoteListFilter.ALL) }
    val visible = filterNotes(notes, query, filter)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MoneySpacing.lg)
            .padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
    ) {
        Text(
            text = stringResource(R.string.tab_notes),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.notes_search)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewOnFocus(),
        )
        MoneyLiquidSwitcher(
            labels = NoteListFilter.entries.map { option ->
                stringResource(
                    when (option) {
                        NoteListFilter.ALL -> R.string.notes_filter_all
                        NoteListFilter.FINANCIAL -> R.string.note_kind_financial
                        NoteListFilter.TEXT -> R.string.note_kind_text
                        NoteListFilter.CLOSED -> R.string.notes_filter_closed
                    },
                )
            },
            selectedIndex = NoteListFilter.entries.indexOf(filter).coerceAtLeast(0),
            onSelected = { index -> filter = NoteListFilter.entries[index] },
        )
        val entrance = rememberListEntrance("notes")
        SearchResultMotion(searchKey = query to filter) {
        if (visible.isEmpty()) {
            EmptyStateMessage(
                title = stringResource(
                    if (notes.isEmpty()) R.string.notes_empty_title else R.string.notes_search_empty,
                ),
                illustration = EmptyIllustration.Notes,
            )
        } else {
            visible.forEachIndexed { index, note ->
                val total = NoteCalculator.totalCents(lines.filter { it.noteId == note.id })
                NoteSwipeRow(
                    note = note,
                    onToggleClosed = { onSetClosed(note, !note.closed) },
                    onDelete = { onDeleteNote(note.id) },
                    modifier = Modifier.listEntrance(index, entrance),
                ) {
                    NoteListRow(
                        note = note,
                        totalCents = total,
                        hideAmounts = hideAmounts,
                        onClick = { onOpenNote(note.id) },
                        onConvertToDebt = if (noteCanConvertToDebt(note) && total > 0L) {
                            { onConvertToDebt(note, total) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun NoteListRow(
    note: FinanceNote,
    totalCents: Long,
    hideAmounts: Boolean = false,
    onClick: () -> Unit,
    onConvertToDebt: (() -> Unit)? = null,
) {
    val markColor = markColor(note.mark)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(markColor.copy(alpha = if (note.mark == NoteMark.NONE) 0.08f else 0.18f))
            .pressScale()
            .clickable(onClick = onClick)
            .padding(MoneySpacing.md),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = note.title, fontWeight = FontWeight.SemiBold)
        val subtitle = when (note.kind) {
            NoteKind.TEXT -> stringResource(R.string.note_kind_text)
            NoteKind.FINANCIAL -> Formatters.currencyFromCents(totalCents, hide = hideAmounts)
        }
        Text(
            text = if (note.closed) {
                stringResource(R.string.note_closed_badge) + " · " + subtitle
            } else {
                subtitle
            },
            color = if (note.mark == NoteMark.NONE) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                markColor
            },
        )
        if (onConvertToDebt != null) {
            TextButton(onClick = onConvertToDebt) {
                Text(stringResource(R.string.note_convert_to_debt))
            }
        }
    }
}

@Composable
private fun NoteEditor(
    note: FinanceNote,
    lines: List<FinanceNoteLine>,
    onBack: () -> Unit,
    onUpdateNote: (FinanceNote) -> Unit,
    onSetMark: (NoteMark) -> Unit,
    onSetClosed: (Boolean) -> Unit,
    onDeleteNote: () -> Unit,
    onAddLine: (String, Long, Long) -> Unit,
    onUpdateLine: (FinanceNoteLine) -> Unit,
    onDeleteLine: (Long) -> Unit,
    onConvertToDebt: () -> Unit = {},
    hideAmounts: Boolean = false,
    onNoteTitleChange: (String) -> Unit = {},
    onNoteBodyChange: (String) -> Unit = {},
    onFlushNoteDraft: (String, String) -> Unit = { title, body ->
        persistText(note, title, body, onUpdateNote)
    },
    noteDraftBlocksRemote: () -> Boolean = { false },
    modifier: Modifier = Modifier,
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var body by remember(note.id) { mutableStateOf(note.body) }
    val latestTitle = rememberUpdatedState(title)
    val latestBody = rememberUpdatedState(body)
    val flushDraft = rememberUpdatedState(onFlushNoteDraft)
    DisposableEffect(note.id) {
        onDispose { flushDraft.value(latestTitle.value, latestBody.value) }
    }
    LaunchedEffect(note.updatedAt, note.title, note.body) {
        if (!noteDraftBlocksRemote()) {
            title = note.title
            body = note.body
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .moneyPredictiveBack {
                onFlushNoteDraft(title, body)
                onBack()
            }
            .verticalScroll(rememberScrollState())
            .padding(MoneySpacing.lg)
            .padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                onFlushNoteDraft(title, body)
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.note_back))
            }
            Text(
                text = stringResource(R.string.tab_notes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                onNoteTitleChange(it)
            },
            label = { Text(stringResource(R.string.note_title_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewOnFocus(),
        )
        when (note.kind) {
            NoteKind.TEXT -> {
                OutlinedTextField(
                    value = body,
                    onValueChange = {
                        body = it
                        onNoteBodyChange(it)
                    },
                    label = { Text(stringResource(R.string.note_body_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(),
                    minLines = 6,
                )
            }
            NoteKind.FINANCIAL -> {
                FinancialNoteBody(
                    note = note,
                    lines = lines,
                    hideAmounts = hideAmounts,
                    onSetMark = onSetMark,
                    onAddLine = onAddLine,
                    onUpdateLine = onUpdateLine,
                    onDeleteLine = onDeleteLine,
                    onTitleCommit = {
                        if (title.isNotBlank() && title.trim() != note.title) {
                            onUpdateNote(note.copy(title = title.trim()))
                        }
                    },
                )
            }
        }
        if (noteCanConvertToDebt(note) && NoteCalculator.totalCents(lines) > 0L) {
            TextButton(onClick = onConvertToDebt) {
                Text(stringResource(R.string.note_convert_to_debt))
            }
        }
        TextButton(onClick = { onSetClosed(!note.closed) }) {
            Text(
                stringResource(if (note.closed) R.string.note_reopen else R.string.note_close),
            )
        }
        TextButton(onClick = onDeleteNote) {
            Text(stringResource(R.string.note_delete), color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun persistText(
    note: FinanceNote,
    title: String,
    body: String,
    onUpdateNote: (FinanceNote) -> Unit,
) {
    val nextTitle = title.trim().ifBlank { note.title }
    if (nextTitle != note.title || body != note.body) {
        onUpdateNote(note.copy(title = nextTitle, body = body))
    }
}

@Composable
private fun FinancialNoteBody(
    note: FinanceNote,
    lines: List<FinanceNoteLine>,
    onSetMark: (NoteMark) -> Unit,
    onAddLine: (String, Long, Long) -> Unit,
    onUpdateLine: (FinanceNoteLine) -> Unit,
    hideAmounts: Boolean = false,
    onDeleteLine: (Long) -> Unit,
    onTitleCommit: () -> Unit,
) {
    var label by remember(note.id) { mutableStateOf("") }
    var amountText by remember(note.id) { mutableStateOf("") }
    var occurredAt by remember(note.id) { mutableStateOf(System.currentTimeMillis()) }
    var editing by remember(note.id) { mutableStateOf<FinanceNoteLine?>(null) }
    var lineError by remember(note.id) { mutableStateOf<String?>(null) }
    val invalidLine = stringResource(R.string.note_line_invalid)
    val nameRequired = stringResource(R.string.error_name_required)
    val amountRequired = stringResource(R.string.error_amount_required)
    val total = NoteCalculator.totalCents(lines)
    val totalColor = markColor(note.mark)

    lines.forEach { line ->
        key(line.id) {
            if (editing?.id == line.id) {
                LineEditor(
                    lineId = line.id,
                    initialLabel = line.label,
                    initialAmountCents = line.amountCents,
                    onCancel = { editing = null },
                    initialOccurredAt = line.occurredAt,
                    onSave = { nextLabel, cents, nextOccurredAt ->
                        onUpdateLine(
                            line.copy(
                                label = nextLabel,
                                amountCents = cents,
                                occurredAt = nextOccurredAt,
                            ),
                        )
                        editing = null
                    },
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = line.label, fontWeight = FontWeight.Medium)
                        Text(text = Formatters.currencyFromCents(line.amountCents, hide = hideAmounts))
                        Text(
                            text = Formatters.date(line.occurredAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { editing = line }) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.note_edit_line))
                    }
                    IconButton(onClick = { onDeleteLine(line.id) }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.note_delete_line_cd, line.label),
                        )
                    }
                }
            }
        }
    }

    Text(
        text = stringResource(
            R.string.note_total_amount,
            Formatters.currencyFromCents(total, hide = hideAmounts),
        ),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = totalColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(totalColor.copy(alpha = 0.12f))
            .padding(MoneySpacing.md),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MoneyFilterChip(
            selected = note.mark == NoteMark.PAID,
            onClick = {
                onTitleCommit()
                onSetMark(NoteMark.PAID)
            },
            label = { Text(stringResource(R.string.note_mark_paid), color = MaterialTheme.colorScheme.primary) },
        )
        MoneyFilterChip(
            selected = note.mark == NoteMark.OWED,
            onClick = {
                onTitleCommit()
                onSetMark(NoteMark.OWED)
            },
            label = { Text(stringResource(R.string.note_mark_owed), color = MaterialTheme.colorScheme.error) },
        )
    }
    Text(
        text = stringResource(R.string.note_add_line),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
    )
    OutlinedTextField(
        value = label,
        onValueChange = {
            label = it
            lineError = null
        },
        label = { Text(stringResource(R.string.note_line_label)) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewOnFocus(),
    )
    MoneyTextField(
        value = amountText,
        onValueChange = {
            amountText = it
            lineError = null
        },
        label = stringResource(R.string.note_line_amount),
        isError = lineError != null,
        supportingText = lineError,
    )
    DatePickerField(
        label = stringResource(R.string.action_date_label),
        selectedDateMillis = occurredAt,
        onDateSelected = { occurredAt = it },
    )
    MoneyButton(
        text = stringResource(R.string.note_add_line),
        onClick = {
            val amountCents = InputValidators.parseAmount(amountText)
            val labelBlank = label.isBlank()
            if (amountCents == null || labelBlank) {
                lineError = when {
                    labelBlank && amountCents == null -> invalidLine
                    labelBlank -> nameRequired
                    else -> amountRequired
                }
                return@MoneyButton
            }
            lineError = null
            onTitleCommit()
            onAddLine(label.trim(), amountCents, occurredAt)
            label = ""
            amountText = ""
            occurredAt = System.currentTimeMillis()
        },
    )
}

@Composable
private fun LineEditor(
    lineId: Long,
    initialLabel: String,
    initialAmountCents: Long,
    initialOccurredAt: Long,
    onCancel: () -> Unit,
    onSave: (String, Long, Long) -> Unit,
) {
    var label by remember(lineId) { mutableStateOf(initialLabel) }
    var amountText by remember(lineId) {
        mutableStateOf(centsToInput(initialAmountCents))
    }
    var occurredAt by remember(lineId) { mutableStateOf(initialOccurredAt) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text(stringResource(R.string.note_line_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewOnFocus(),
        )
        MoneyTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = stringResource(R.string.note_line_amount),
        )
        DatePickerField(
            label = stringResource(R.string.action_date_label),
            selectedDateMillis = occurredAt,
            onDateSelected = { occurredAt = it },
        )
        Row {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
            TextButton(onClick = {
                val amountCents = InputValidators.parseAmount(amountText) ?: return@TextButton
                if (label.isBlank()) return@TextButton
                onSave(label.trim(), amountCents, occurredAt)
            }) { Text(stringResource(R.string.action_save)) }
        }
    }
}

@Composable
private fun markColor(mark: NoteMark): Color = when (mark) {
    NoteMark.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    NoteMark.PAID -> MaterialTheme.colorScheme.primary
    NoteMark.OWED -> MaterialTheme.colorScheme.error
}
