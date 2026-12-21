package com.example.money.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import com.example.money.ui.motion.predictiveBackScale
import com.example.money.ui.motion.predictiveBackTranslation
import com.example.money.ui.motion.validationShakeOffset
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.hapticConstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyMotionTest {
    @Test
    fun pressScale_isALightShrink() {
        assertEquals(0.97f, MoneyMotion.pressScale)
        assertEquals(0.96f, MoneyMotion.sheetDepthScale)
        assertEquals(30, MoneyMotion.staggerMs)
        assertEquals(8, MoneyMotion.staggerCap)
    }

    @Test
    fun spring_snapsWhenMotionIsOff() {
        assertTrue(MoneyMotion.springSpec<Float>(false) is SnapSpec)
        assertTrue(MoneyMotion.pressSpec<Float>(false) is SnapSpec)
        assertTrue(MoneyMotion.spec<Float>(false) is SnapSpec)
        assertTrue(MoneyMotion.sheetSpec<Float>(false) is SnapSpec)
    }

    @Test
    fun spring_isUsedWhenMotionIsOn() {
        assertTrue(MoneyMotion.springSpec<Float>(true) is SpringSpec)
        assertTrue(MoneyMotion.pressSpec<Float>(true) is SpringSpec)
        assertTrue(MoneyMotion.sheetSpec<Float>(true) is SpringSpec)
        assertTrue(MoneyMotion.spec<Float>(true) is SpringSpec)
        assertTrue(MoneyMotion.effectsSpec<Float>(true) is SpringSpec)
        assertTrue(MoneyMotion.spatialSpec<Float>(true) is SpringSpec)
    }

    @Test
    fun durations_stayInsideMaterialShortAndMedium() {
        assertTrue(MoneyMotion.short in 50..200)
        assertTrue(MoneyMotion.medium in 200..300)
        assertTrue(MoneyMotion.long in 300..450)
        assertTrue(MoneyMotion.fadeOut <= 120)
        assertTrue(MoneyMotion.fadeIn <= 200)
    }

    @Test
    fun springs_usePixelLowBouncySpatialTokens() {
        val spatial = MoneyMotion.springSpec<Float>(true) as SpringSpec
        val sheet = MoneyMotion.sheetSpec<Float>(true) as SpringSpec
        val effects = MoneyMotion.effectsSpec<Float>(true) as SpringSpec
        val press = MoneyMotion.pressSpec<Float>(true) as SpringSpec
        assertEquals(Spring.DampingRatioLowBouncy, spatial.dampingRatio)
        assertEquals(Spring.StiffnessMediumLow, spatial.stiffness)
        assertEquals(Spring.DampingRatioLowBouncy, sheet.dampingRatio)
        assertEquals(Spring.StiffnessMediumLow, sheet.stiffness)
        assertTrue(effects.dampingRatio >= 1f)
        assertTrue(press.dampingRatio >= 1f)
        assertTrue(press.stiffness >= Spring.StiffnessMedium)
    }

    @Test
    fun swipeScale_growsFromRestToThresholdPop() {
        assertEquals(0.75f, MoneyMotion.swipeActionScale(0f), 0.001f)
        assertEquals(1.15f, MoneyMotion.swipeActionScale(1f), 0.001f)
        assertTrue(MoneyMotion.swipeActionScale(0.5f) > 0.75f)
        assertTrue(MoneyMotion.swipeCrossedThreshold(0.4f, 0.5f))
        assertFalse(MoneyMotion.swipeCrossedThreshold(0.6f, 0.7f))
        assertFalse(MoneyMotion.swipeCrossedThreshold(0.2f, 0.3f))
    }

    @Test
    fun haptics_matchPlatformConstants() {
        assertEquals(
            HapticFeedbackConstants.CONFIRM,
            hapticConstant(MoneyHaptic.Confirm, Build.VERSION_CODES.R),
        )
        assertEquals(
            HapticFeedbackConstants.VIRTUAL_KEY,
            hapticConstant(MoneyHaptic.Confirm, Build.VERSION_CODES.N),
        )
        assertEquals(
            HapticFeedbackConstants.REJECT,
            hapticConstant(MoneyHaptic.Reject, Build.VERSION_CODES.R),
        )
        assertEquals(
            HapticFeedbackConstants.LONG_PRESS,
            hapticConstant(MoneyHaptic.Reject, Build.VERSION_CODES.N),
        )
        assertEquals(
            HapticFeedbackConstants.CLOCK_TICK,
            hapticConstant(MoneyHaptic.ClockTick, Build.VERSION_CODES.N),
        )
        assertEquals(
            HapticFeedbackConstants.LONG_PRESS,
            hapticConstant(MoneyHaptic.LongPress, Build.VERSION_CODES.N),
        )
        assertEquals(
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK,
            hapticConstant(MoneyHaptic.Tick, Build.VERSION_CODES.UPSIDE_DOWN_CAKE),
        )
        assertEquals(
            HapticFeedbackConstants.CLOCK_TICK,
            hapticConstant(MoneyHaptic.Tick, Build.VERSION_CODES.TIRAMISU),
        )
        assertEquals(
            HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE,
            hapticConstant(MoneyHaptic.GestureThreshold, Build.VERSION_CODES.UPSIDE_DOWN_CAKE),
        )
        assertEquals(
            HapticFeedbackConstants.GESTURE_START,
            hapticConstant(MoneyHaptic.GestureThreshold, Build.VERSION_CODES.R),
        )
        assertEquals(
            HapticFeedbackConstants.VIRTUAL_KEY,
            hapticConstant(MoneyHaptic.GestureThreshold, Build.VERSION_CODES.N),
        )
    }

    @Test
    fun validationShake_startsAndEndsAtRest() {
        assertEquals(0f, validationShakeOffset(0f), 0.01f)
        assertEquals(0f, validationShakeOffset(1f), 0.01f)
        assertTrue(validationShakeOffset(0.2f) > 0f)
        assertTrue(validationShakeOffset(0.4f) < 0f)
    }

    @Test
    fun predictiveBack_easesTheOutgoingScreen() {
        assertEquals(1f, predictiveBackScale(0f), 0.001f)
        assertTrue(predictiveBackScale(1f) < 1f)
        assertEquals(0f, predictiveBackTranslation(0f, 1000f), 0.001f)
        assertTrue(predictiveBackTranslation(1f, 1000f) > 0f)
    }
}
