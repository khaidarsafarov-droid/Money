package com.example.money.staged

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class StagedDeleteKind {
    DEBT,
    GOAL,
}

data class StagedDeleteKey(
    val kind: StagedDeleteKind,
    val id: Long,
)

data class StagedDeleteRecord(
    val kind: StagedDeleteKind,
    val id: Long,
    val stagedUntilUtc: Long,
) {
    val key: StagedDeleteKey get() = StagedDeleteKey(kind, id)
}

interface StagedDeleteTracker {
    suspend fun save(records: List<StagedDeleteRecord>)
    suspend fun load(): List<StagedDeleteRecord>
}

class MemoryStagedDeleteTracker : StagedDeleteTracker {
    private val records = mutableListOf<StagedDeleteRecord>()

    override suspend fun save(records: List<StagedDeleteRecord>) {
        this.records.clear()
        this.records.addAll(records)
    }

    override suspend fun load(): List<StagedDeleteRecord> = records.toList()
}

fun encodeStagedDeletes(records: List<StagedDeleteRecord>): String =
    records.joinToString("\n") { record ->
        "${record.kind.name}|${record.id}|${record.stagedUntilUtc}"
    }

fun decodeStagedDeletes(raw: String): List<StagedDeleteRecord> =
    raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != 3) return@mapNotNull null
            val kind = runCatching { StagedDeleteKind.valueOf(parts[0]) }.getOrNull()
                ?: return@mapNotNull null
            val id = parts[1].toLongOrNull() ?: return@mapNotNull null
            val until = parts[2].toLongOrNull() ?: return@mapNotNull null
            StagedDeleteRecord(kind, id, until)
        }
        .toList()

/**
 * Owns the undo window for debt and goal deletes. The timer lives on an
 * application scope, so leaving a screen or rotating the device does not
 * commit or drop the undo.
 */
class StagedDeleteCoordinator(
    private val scope: CoroutineScope,
    private val tracker: StagedDeleteTracker,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val windowMillis: Long = WINDOW_MILLIS,
    private val finalizer: suspend (StagedDeleteRecord) -> Unit,
    private val onRestored: suspend (StagedDeleteRecord) -> Unit = {},
    private val onStaged: suspend (StagedDeleteRecord) -> Unit = {},
    private val onUndone: suspend (StagedDeleteRecord) -> Unit = {},
) {
    private val mutex = Mutex()
    private val pending = LinkedHashMap<StagedDeleteKey, StagedDeleteRecord>()
    private val jobs = HashMap<StagedDeleteKey, Job>()
    private val _records = MutableStateFlow<List<StagedDeleteRecord>>(emptyList())

    val records: StateFlow<List<StagedDeleteRecord>> = _records.asStateFlow()

    fun stage(kind: StagedDeleteKind, id: Long) {
        scope.launch { stageNow(kind, id) }
    }

    fun undo(kind: StagedDeleteKind, id: Long) {
        scope.launch { undoNow(kind, id) }
    }

    suspend fun stageNow(kind: StagedDeleteKind, id: Long) {
        val record = StagedDeleteRecord(
            kind = kind,
            id = id,
            stagedUntilUtc = clock() + windowMillis,
        )
        mutex.withLock {
            pending[record.key] = record
            scheduleLocked(record)
            persistLocked()
        }
        onStaged(record)
    }

    suspend fun undoNow(kind: StagedDeleteKind, id: Long): Boolean {
        val removed = mutex.withLock {
            val key = StagedDeleteKey(kind, id)
            val record = pending.remove(key) ?: return@withLock null
            jobs.remove(key)?.cancel()
            persistLocked()
            record
        } ?: return false
        onUndone(removed)
        return true
    }

    suspend fun commitNow(kind: StagedDeleteKind, id: Long) {
        val record = mutex.withLock {
            val key = StagedDeleteKey(kind, id)
            val removed = pending.remove(key) ?: return@withLock null
            jobs.remove(key)?.cancel()
            persistLocked()
            removed
        } ?: return
        finalizer(record)
    }

    suspend fun recover() {
        val now = clock()
        val expired = mutableListOf<StagedDeleteRecord>()
        val restored = mutableListOf<StagedDeleteRecord>()
        mutex.withLock {
            tracker.load().forEach { record ->
                if (pending.containsKey(record.key)) return@forEach
                if (record.stagedUntilUtc <= now) {
                    expired += record
                } else {
                    pending[record.key] = record
                    scheduleLocked(record)
                    restored += record
                }
            }
            persistLocked()
        }
        restored.forEach { onRestored(it) }
        expired.forEach { finalizer(it) }
    }

    private fun scheduleLocked(record: StagedDeleteRecord) {
        jobs.remove(record.key)?.cancel()
        jobs[record.key] = scope.launch {
            val wait = record.stagedUntilUtc - clock()
            if (wait > 0L) delay(wait)
            finalizeIfCurrent(record)
        }
    }

    private suspend fun finalizeIfCurrent(record: StagedDeleteRecord) {
        val current = mutex.withLock {
            val stored = pending[record.key]
            if (stored == null || stored.stagedUntilUtc != record.stagedUntilUtc) return
            pending.remove(record.key)
            jobs.remove(record.key)
            persistLocked()
            stored
        }
        finalizer(current)
    }

    private suspend fun persistLocked() {
        _records.value = pending.values.sortedBy { it.stagedUntilUtc }
        tracker.save(_records.value)
    }

    companion object {
        const val WINDOW_MILLIS: Long = 5_000L
    }
}
