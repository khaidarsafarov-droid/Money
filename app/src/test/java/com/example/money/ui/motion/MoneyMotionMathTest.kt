package com.example.money.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyMotionMathTest {
    @Test
    fun reduceMotion_requiresBothScales() {
        assertFalse(MoneyMotionMath.motionEnabled(0f, 1f))
        assertFalse(MoneyMotionMath.motionEnabled(1f, 0f))
        assertTrue(MoneyMotionMath.motionEnabled(1f, 1f))
    }

    @Test
    fun sheetDepth_scalesOnlyWhenOpenAndMotionOn() {
        assertEquals(1f, MoneyMotionMath.sheetDepthScale(open = false, motionEnabled = true))
        assertEquals(1f, MoneyMotionMath.sheetDepthScale(open = true, motionEnabled = false))
        assertEquals(0.96f, MoneyMotionMath.sheetDepthScale(open = true, motionEnabled = true))
        assertTrue(MoneyMotionMath.sheetDepthScale in 0.95f..0.97f)
        assertEquals(0f, MoneyMotionMath.sheetDepthCornerDp(open = true, motionEnabled = false))
        assertEquals(28f, MoneyMotionMath.sheetDepthCornerDp(open = true, motionEnabled = true))
    }

    @Test
    fun stagger_capsDelayAndSkipsWhenMotionOff() {
        assertEquals(0, MoneyMotionMath.staggerDelayMs(0, motionEnabled = true))
        assertEquals(30, MoneyMotionMath.staggerDelayMs(1, motionEnabled = true))
        assertEquals(240, MoneyMotionMath.staggerDelayMs(8, motionEnabled = true))
        assertEquals(240, MoneyMotionMath.staggerDelayMs(40, motionEnabled = true))
        assertEquals(0, MoneyMotionMath.staggerDelayMs(5, motionEnabled = false))
        assertEquals(0, MoneyMotionMath.staggerWindowMs(motionEnabled = false))
        assertTrue(MoneyMotionMath.staggerWindowMs(motionEnabled = true) > 240)
        assertEquals(1f, MoneyMotionMath.staggerAlpha(0f, motionEnabled = false))
        assertEquals(0.4f, MoneyMotionMath.staggerAlpha(0.4f, motionEnabled = true))
    }

    @Test
    fun liquidPill_clampsIndexAndMeasuresEqualSegments() {
        assertEquals(0, MoneyMotionMath.liquidIndex(-2, 3))
        assertEquals(2, MoneyMotionMath.liquidIndex(9, 3))
        assertEquals(0f, MoneyMotionMath.liquidOffsetPx(1, 0, 300f))
        assertEquals(100f, MoneyMotionMath.liquidOffsetPx(1, 3, 300f), 0.01f)
        assertEquals(100f, MoneyMotionMath.liquidWidthPx(3, 300f), 0.01f)
    }

    @Test
    fun swipeDismiss_tracksFingerAndClosesPastThreshold() {
        assertEquals(0.5f, MoneyMotionMath.swipeDismissProgress(50f, 100f), 0.001f)
        assertTrue(MoneyMotionMath.swipeDismissBackgroundAlpha(0f) > MoneyMotionMath.swipeDismissBackgroundAlpha(1f))
        assertTrue(MoneyMotionMath.swipeDismissShouldClose(0.3f, 0f))
        assertTrue(MoneyMotionMath.swipeDismissShouldClose(0.05f, 1600f))
        assertFalse(MoneyMotionMath.swipeDismissShouldClose(0.05f, 10f))
        assertTrue(MoneyMotionMath.swipeDismissShouldClose(0.3f, 0f, motionEnabled = false))
    }

    @Test
    fun celebration_skipsParticlesWhenMotionOff() {
        assertEquals(0, MoneyMotionMath.celebrationParticleCount(false))
        assertEquals(14, MoneyMotionMath.celebrationParticleCount(true))
        assertEquals(0, MoneyMotionMath.celebrationDurationMs(false))
        assertTrue(MoneyMotionMath.celebrationDurationMs(true) in 400..900)
        assertEquals(0.97f, MoneyMotionMath.pressScale)
    }

    @Test
    fun goalCompletion_ignoresTheFirstSnapshot() {
        assertTrue(MoneyMotionMath.newlyCompletedIds(null, setOf(1L, 2L)).isEmpty())
        assertEquals(setOf(3L), MoneyMotionMath.newlyCompletedIds(setOf(1L), setOf(1L, 3L)))
        assertTrue(MoneyMotionMath.newlyCompletedIds(setOf(1L, 3L), setOf(1L)).isEmpty())
    }
}
