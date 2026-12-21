package com.example.money.ui.motion

/**
 * Pure motion math used by Compose helpers and unit tests.
 * Keep these functions free of Android framework types so JVM tests stay fast.
 */
object MoneyMotionMath {
    const val sheetDepthScale = 0.96f
    const val sheetDepthCornerDp = 28f
    const val staggerMs = 30
    const val staggerCap = 8
    const val staggerTravelDp = 12f
    const val celebrationDurationMs = 720
    const val celebrationParticleCount = 14
    const val swipeDismissFraction = 0.22f
    const val swipeDismissVelocity = 1400f
    const val pressScale = 0.97f

    fun motionEnabled(animatorScale: Float, transitionScale: Float): Boolean =
        animatorScale > 0f && transitionScale > 0f

    fun sheetDepthScale(open: Boolean, motionEnabled: Boolean): Float =
        if (open && motionEnabled) sheetDepthScale else 1f

    fun sheetDepthCornerDp(open: Boolean, motionEnabled: Boolean): Float =
        if (open && motionEnabled) sheetDepthCornerDp else 0f

    fun staggerDelayMs(
        index: Int,
        motionEnabled: Boolean,
        staggerMs: Int = this.staggerMs,
        cap: Int = staggerCap,
    ): Int {
        if (!motionEnabled || index <= 0) return 0
        return index.coerceAtMost(cap) * staggerMs
    }

    fun staggerWindowMs(
        motionEnabled: Boolean,
        staggerMs: Int = this.staggerMs,
        cap: Int = staggerCap,
        settleMs: Int = 220,
    ): Int {
        if (!motionEnabled) return 0
        return staggerDelayMs(cap, true, staggerMs, cap) + settleMs
    }

    fun staggerAlpha(progress: Float, motionEnabled: Boolean): Float {
        if (!motionEnabled) return 1f
        return progress.coerceIn(0f, 1f)
    }

    fun liquidIndex(selectedIndex: Int, count: Int): Int {
        if (count <= 0) return 0
        return selectedIndex.coerceIn(0, count - 1)
    }

    fun liquidOffsetPx(selectedIndex: Int, count: Int, trackWidthPx: Float): Float {
        if (count <= 0 || trackWidthPx <= 0f) return 0f
        val width = trackWidthPx / count
        return liquidIndex(selectedIndex, count) * width
    }

    fun liquidWidthPx(count: Int, trackWidthPx: Float): Float {
        if (count <= 0 || trackWidthPx <= 0f) return 0f
        return trackWidthPx / count
    }

    fun swipeDismissProgress(dragPx: Float, heightPx: Float): Float {
        if (heightPx <= 0f) return 0f
        return (dragPx / heightPx).coerceIn(0f, 1f)
    }

    fun swipeDismissBackgroundAlpha(progress: Float): Float =
        (1f - progress.coerceIn(0f, 1f) * 0.72f).coerceIn(0.28f, 1f)

    fun swipeDismissShouldClose(
        progress: Float,
        velocityPxPerSec: Float,
        motionEnabled: Boolean = true,
    ): Boolean {
        if (!motionEnabled) return progress >= swipeDismissFraction
        return progress >= swipeDismissFraction || velocityPxPerSec >= swipeDismissVelocity
    }

    fun celebrationParticleCount(motionEnabled: Boolean): Int =
        if (motionEnabled) celebrationParticleCount else 0

    fun celebrationDurationMs(motionEnabled: Boolean): Int =
        if (motionEnabled) celebrationDurationMs else 0

    fun newlyCompletedIds(previous: Set<Long>?, current: Set<Long>): Set<Long> {
        if (previous == null) return emptySet()
        return current - previous
    }
}
