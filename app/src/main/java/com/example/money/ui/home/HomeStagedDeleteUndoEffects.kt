package com.example.money.ui.home

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.staged.StagedDeleteKind
import com.example.money.ui.debtors.DebtorsViewModel
import com.example.money.ui.goal.GoalViewModel
import com.example.money.ui.util.HapticStrength
import com.example.money.ui.util.vibrate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal class HomeUndoController(
    val snackbarGate: HomeSnackbarGate,
    private val defaultMessage: String,
    private val undoLabel: String,
    private val scope: CoroutineScope,
    private val snackbarHostState: SnackbarHostState,
    private val onVibrate: () -> Unit,
) {
    fun offerUndo(
        message: String = defaultMessage,
        start: () -> Unit = {},
        commit: () -> Unit = {},
        undo: () -> Unit,
    ) {
        start()
        val session = UndoSession(commit = commit, undo = undo)
        scope.launch {
            var undone = false
            try {
                snackbarGate.turn { token ->
                    val result = withTimeoutOrNull(5_000) {
                        snackbarHostState.showSnackbar(
                            message = message,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Indefinite,
                        )
                    }
                    undone = result == SnackbarResult.ActionPerformed
                    if (undone) onVibrate()
                    snackbarGate.dismissOwned(token) {
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                }
            } finally {
                session.finish(undone && isActive)
            }
        }
    }
}

@Composable
internal fun rememberHomeUndoController(
    scope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
): HomeUndoController {
    val context = LocalContext.current
    val noteDeletedMessage = stringResource(R.string.note_deleted)
    val undoDeleteLabel = stringResource(R.string.action_undo)
    val snackbarGate = remember { HomeSnackbarGate() }
    return HomeUndoController(
        snackbarGate = snackbarGate,
        defaultMessage = noteDeletedMessage,
        undoLabel = undoDeleteLabel,
        scope = scope,
        snackbarHostState = snackbarHostState,
        onVibrate = { vibrate(context, HapticStrength.MEDIUM) },
    )
}

@Composable
internal fun HomeStagedDeleteSnackbarEffect(
    app: MoneyApplication,
    snackbarGate: HomeSnackbarGate,
    snackbarHostState: SnackbarHostState,
    debtorsViewModel: DebtorsViewModel,
    goalViewModel: GoalViewModel,
) {
    val context = LocalContext.current
    val debtorDeletedMessage = stringResource(R.string.msg_debtor_deleted)
    val goalDeletedMessage = stringResource(R.string.msg_goal_deleted)
    val undoDeleteLabel = stringResource(R.string.action_undo)
    val seenDeleteKeys = remember { mutableSetOf<String>() }

    LaunchedEffect(Unit) {
        app.stagedDeleteCoordinator.records.collect { records ->
            records.sortedBy { it.stagedUntilUtc }.forEach { record ->
                val key = "${record.kind.name}:${record.id}:${record.stagedUntilUtc}"
                if (!seenDeleteKeys.add(key)) return@forEach
                launch {
                    snackbarGate.turn {
                        val message = when (record.kind) {
                            StagedDeleteKind.DEBT -> debtorDeletedMessage
                            StagedDeleteKind.GOAL -> goalDeletedMessage
                        }
                        val remaining = (record.stagedUntilUtc - System.currentTimeMillis()).coerceAtLeast(1L)
                        val result = withTimeoutOrNull(remaining) {
                            snackbarHostState.showSnackbar(
                                message = message,
                                actionLabel = undoDeleteLabel,
                                duration = SnackbarDuration.Indefinite,
                            )
                        }
                        when (result) {
                            SnackbarResult.ActionPerformed -> {
                                vibrate(context, HapticStrength.MEDIUM)
                                app.stagedDeleteCoordinator.undoNow(record.kind, record.id)
                                when (record.kind) {
                                    StagedDeleteKind.DEBT -> debtorsViewModel.unstageDelete(record.id)
                                    StagedDeleteKind.GOAL -> goalViewModel.unstageDelete(record.id)
                                }
                            }
                            SnackbarResult.Dismissed ->
                                app.stagedDeleteCoordinator.commitNow(record.kind, record.id)
                            null -> Unit
                        }
                    }
                }
            }
        }
    }
}
