package com.example.money.ui.trash

import com.example.money.data.trash.TrashItem
import com.example.money.staged.StagedDeleteKind
import org.junit.Assert.assertEquals
import org.junit.Test

class Phase3TrashTest {

    @Test
    fun trashFilterKeepsDebtsAndGoalsApart() {
        val debt = item(StagedDeleteKind.DEBT, 1, "Долг")
        val goal = item(StagedDeleteKind.GOAL, 2, "Цель")
        val items = listOf(debt, goal)
        assertEquals(items, filterTrash(items, TrashFilter.ALL))
        assertEquals(listOf(debt), filterTrash(items, TrashFilter.DEBTS))
        assertEquals(listOf(goal), filterTrash(items, TrashFilter.GOALS))
    }

    private fun item(kind: StagedDeleteKind, id: Long, title: String) = TrashItem(
        kind = kind,
        id = id,
        title = title,
        deletedAtUtc = 1L,
        syncId = "s$id",
        logicalClock = 1L,
        originDeviceId = "d",
    )
}
