package com.example.money.ads

/**
 * Pure frequency-capping policy for interstitial ads.
 *
 * Interstitials are shown ONLY after natural completed actions, strictly capped by
 * both action count (>= 3 completed actions) and cooldown (>= 180 seconds), never
 * during first launch/onboarding, never while editing, and NEVER when ad-free.
 */
class InterstitialFrequencyPolicy(
    private val minCompletedActions: Int = DEFAULT_MIN_COMPLETED_ACTIONS,
    private val minCooldownMs: Long = DEFAULT_MIN_COOLDOWN_MS,
) {
    private var completedActionsSinceLastShow: Int = 0
    private var lastShownAtEpochMillis: Long? = null

    fun recordCompletedAction(
        isAdFree: Boolean,
        isOnboardingCompleted: Boolean,
        isEditing: Boolean,
        nowEpochMillis: Long,
    ): Boolean {
        if (isAdFree || !isOnboardingCompleted || isEditing) {
            return false
        }
        completedActionsSinceLastShow += 1
        if (completedActionsSinceLastShow < minCompletedActions) {
            return false
        }
        val lastShown = lastShownAtEpochMillis
        if (lastShown != null && nowEpochMillis - lastShown < minCooldownMs) {
            return false
        }
        return true
    }

    fun markShown(nowEpochMillis: Long) {
        completedActionsSinceLastShow = 0
        lastShownAtEpochMillis = nowEpochMillis
    }

    fun reset() {
        completedActionsSinceLastShow = 0
        lastShownAtEpochMillis = null
    }

    companion object {
        const val DEFAULT_MIN_COMPLETED_ACTIONS = 3
        const val DEFAULT_MIN_COOLDOWN_MS = 180_000L
    }
}
