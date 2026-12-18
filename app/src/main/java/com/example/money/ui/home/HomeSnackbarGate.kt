package com.example.money.ui.home

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shows one home snackbar at a time. [dismissOwned] ignores a snackbar that
 * belongs to a later turn, so closing one undo window cannot commit another.
 */
class HomeSnackbarGate {
    private val mutex = Mutex()
    private var activeToken: Long = 0L
    private var issued: Long = 0L

    suspend fun <T> turn(block: suspend (token: Long) -> T): T = mutex.withLock {
        val token = ++issued
        activeToken = token
        try {
            block(token)
        } finally {
            if (activeToken == token) activeToken = 0L
        }
    }

    fun owns(token: Long): Boolean = activeToken == token

    fun dismissOwned(token: Long, dismissCurrent: () -> Unit) {
        if (owns(token)) dismissCurrent()
    }
}
