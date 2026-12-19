package com.example.money.ui.trash

import com.example.money.data.trash.TrashItem
import com.example.money.staged.StagedDeleteKind

enum class TrashFilter {
    ALL,
    DEBTS,
    GOALS,
}

internal fun filterTrash(items: List<TrashItem>, filter: TrashFilter): List<TrashItem> =
    when (filter) {
        TrashFilter.ALL -> items
        TrashFilter.DEBTS -> items.filter { it.kind == StagedDeleteKind.DEBT }
        TrashFilter.GOALS -> items.filter { it.kind == StagedDeleteKind.GOAL }
    }
