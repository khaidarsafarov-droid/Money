package com.example.money.staged

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StagedDeleteCoordinatorTest {

    @Test
    fun undoBeforeFiveSecondsDoesNotFinalize() = runTest {
        val finalized = mutableListOf<Long>()
        val tracker = MemoryStagedDeleteTracker()
        val coordinator = coordinator(tracker) { finalized += it.id }

        coordinator.stageNow(StagedDeleteKind.DEBT, 1L)
        runCurrent()
        advanceTimeBy(4_999)
        runCurrent()

        assertTrue(finalized.isEmpty())
        assertEquals(listOf(1L), tracker.load().map { it.id })
        assertTrue(coordinator.undoNow(StagedDeleteKind.DEBT, 1L))

        advanceTimeBy(5_000)
        runCurrent()

        assertTrue(finalized.isEmpty())
        assertTrue(tracker.load().isEmpty())
        assertTrue(coordinator.records.value.isEmpty())
    }

    @Test
    fun finalizeAfterFiveSeconds() = runTest {
        val finalized = mutableListOf<StagedDeleteRecord>()
        val tracker = MemoryStagedDeleteTracker()
        val coordinator = coordinator(tracker) { finalized += it }

        coordinator.stageNow(StagedDeleteKind.GOAL, 8L)
        runCurrent()
        advanceTimeBy(4_999)
        runCurrent()
        assertTrue(finalized.isEmpty())

        advanceTimeBy(1)
        runCurrent()

        assertEquals(listOf(8L), finalized.map { it.id })
        assertEquals(StagedDeleteKind.GOAL, finalized.single().kind)
        assertTrue(tracker.load().isEmpty())
    }

    @Test
    fun recoverFinalizesExpiredAndKeepsTheRestOfTheWindow() = runTest {
        val tracker = MemoryStagedDeleteTracker()
        val now = 20_000L
        tracker.save(
            listOf(
                StagedDeleteRecord(StagedDeleteKind.DEBT, 3L, stagedUntilUtc = 10_000L),
                StagedDeleteRecord(StagedDeleteKind.GOAL, 4L, stagedUntilUtc = now + 2_000L),
            ),
        )
        val finalized = mutableListOf<Long>()
        val restored = mutableListOf<Long>()
        val coordinator = StagedDeleteCoordinator(
            scope = backgroundScope,
            tracker = tracker,
            clock = { testScheduler.currentTime + now },
            finalizer = { finalized += it.id },
            onRestored = { restored += it.id },
        )

        coordinator.recover()
        runCurrent()

        assertEquals(listOf(3L), finalized)
        assertEquals(listOf(4L), restored)
        assertEquals(listOf(4L), coordinator.records.value.map { it.id })

        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(listOf(3L, 4L), finalized)
        assertTrue(tracker.load().isEmpty())
    }

    @Test
    fun codecRoundTrip() {
        val records = listOf(
            StagedDeleteRecord(StagedDeleteKind.DEBT, 11L, 1_700_000_000_000L),
            StagedDeleteRecord(StagedDeleteKind.GOAL, 12L, 1_700_000_005_000L),
        )
        assertEquals(records, decodeStagedDeletes(encodeStagedDeletes(records)))
        assertTrue(decodeStagedDeletes("nope\n").isEmpty())
    }

    private fun kotlinx.coroutines.test.TestScope.coordinator(
        tracker: StagedDeleteTracker,
        finalizer: suspend (StagedDeleteRecord) -> Unit,
    ): StagedDeleteCoordinator = StagedDeleteCoordinator(
        scope = backgroundScope,
        tracker = tracker,
        clock = { testScheduler.currentTime },
        finalizer = finalizer,
    )
}
