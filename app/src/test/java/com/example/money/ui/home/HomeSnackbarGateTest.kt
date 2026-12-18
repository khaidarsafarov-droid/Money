package com.example.money.ui.home

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSnackbarGateTest {

    @Test
    fun turnsDoNotOverlapAndDismissOnlyTheOwner() = runTest {
        val gate = HomeSnackbarGate()
        val order = mutableListOf<String>()
        val dismissed = mutableListOf<Long>()

        val first = async {
            gate.turn { token ->
                order += "first-start"
                delay(50)
                gate.dismissOwned(token) { dismissed += token }
                gate.dismissOwned(token + 1) { dismissed += token + 1 }
                order += "first-end"
                token
            }
        }
        val second = async {
            gate.turn { token ->
                order += "second"
                assertFalse(gate.owns(first.await()))
                token
            }
        }

        val firstToken = first.await()
        val secondToken = second.await()

        assertEquals(listOf("first-start", "first-end", "second"), order)
        assertEquals(listOf(firstToken), dismissed)
        assertTrue(secondToken != firstToken)
        assertFalse(gate.owns(firstToken))
        assertFalse(gate.owns(secondToken))
    }
}
