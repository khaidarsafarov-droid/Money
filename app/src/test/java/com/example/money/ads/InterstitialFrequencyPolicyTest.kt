package com.example.money.ads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialFrequencyPolicyTest {

    @Test
    fun disabledWhenAdFree() {
        val policy = InterstitialFrequencyPolicy()
        repeat(10) { i ->
            assertFalse(
                policy.recordCompletedAction(
                    isAdFree = true,
                    isOnboardingCompleted = true,
                    isEditing = false,
                    nowEpochMillis = i * 300_000L,
                ),
            )
        }
    }

    @Test
    fun disabledDuringOnboardingOrEditing() {
        val policy = InterstitialFrequencyPolicy()
        repeat(5) { i ->
            assertFalse(
                policy.recordCompletedAction(
                    isAdFree = false,
                    isOnboardingCompleted = false,
                    isEditing = false,
                    nowEpochMillis = i * 300_000L,
                ),
            )
        }
        repeat(5) { i ->
            assertFalse(
                policy.recordCompletedAction(
                    isAdFree = false,
                    isOnboardingCompleted = true,
                    isEditing = true,
                    nowEpochMillis = (i + 10) * 300_000L,
                ),
            )
        }
    }

    @Test
    fun enforcesMinActionsAndCooldown() {
        val policy = InterstitialFrequencyPolicy(
            minCompletedActions = 3,
            minCooldownMs = 180_000L,
        )
        val t0 = 1_000_000L

        assertFalse(policy.recordCompletedAction(false, true, false, t0))
        assertFalse(policy.recordCompletedAction(false, true, false, t0 + 1_000L))
        assertTrue(policy.recordCompletedAction(false, true, false, t0 + 2_000L))

        val shownAt = t0 + 2_000L
        policy.markShown(shownAt)

        // 3 actions before cooldown expires -> still blocked
        assertFalse(policy.recordCompletedAction(false, true, false, shownAt + 10_000L))
        assertFalse(policy.recordCompletedAction(false, true, false, shownAt + 20_000L))
        assertFalse(policy.recordCompletedAction(false, true, false, shownAt + 179_999L))

        // Cooldown elapsed and >= 3 actions recorded -> allowed
        assertTrue(policy.recordCompletedAction(false, true, false, shownAt + 180_000L))
    }
}
