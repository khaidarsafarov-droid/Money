package com.example.money.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

object MoneyMotion {
    /** M3 short3. Kept for reduced-motion fallbacks and fade delays. */
    const val short = 150

    /** M3 medium1. */
    const val medium = 250

    /** M3 medium4. */
    const val long = 400
    const val fadeOut = 100
    const val fadeIn = 150
    const val pressScale = 0.97f
    const val sheetDepthScale = 0.96f
    const val staggerMs = 30
    const val staggerCap = 8

    /** Pixel / Material 3 Expressive spatial bounce. */
    const val springDamping = Spring.DampingRatioLowBouncy
    const val springStiffness = Spring.StiffnessMediumLow

    /** Effects (opacity, color) stay critically damped so they do not overshoot. */
    const val effectsDamping = Spring.DampingRatioNoBouncy
    const val effectsStiffness = Spring.StiffnessMedium

    const val pressDamping = Spring.DampingRatioNoBouncy
    const val pressStiffness = Spring.StiffnessMedium

    /** Sheet travel uses the same expressive spatial spring as cards. */
    const val sheetDamping = Spring.DampingRatioLowBouncy
    const val sheetStiffness = Spring.StiffnessMediumLow

    const val swipeIconMinScale = 0.75f
    const val swipeIconMaxScale = 1.15f
    const val swipeThreshold = 0.5f

    val emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val emphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    fun <T> spec(enabled: Boolean, durationMillis: Int = medium): FiniteAnimationSpec<T> =
        if (enabled) {
            spring(dampingRatio = effectsDamping, stiffness = effectsStiffness)
        } else {
            snap()
        }

    fun <T> effectsSpec(enabled: Boolean): FiniteAnimationSpec<T> = spec(enabled)

    fun <T> springSpec(enabled: Boolean): FiniteAnimationSpec<T> =
        if (enabled) {
            spring(dampingRatio = springDamping, stiffness = springStiffness)
        } else {
            snap()
        }

    fun <T> spatialSpec(enabled: Boolean): FiniteAnimationSpec<T> = springSpec(enabled)

    fun <T> pressSpec(enabled: Boolean): FiniteAnimationSpec<T> =
        if (enabled) {
            spring(dampingRatio = pressDamping, stiffness = pressStiffness)
        } else {
            snap()
        }

    fun <T> sheetSpec(enabled: Boolean): FiniteAnimationSpec<T> =
        if (enabled) {
            spring(dampingRatio = sheetDamping, stiffness = sheetStiffness)
        } else {
            snap()
        }

    fun swipeActionScale(progress: Float): Float {
        val t = progress.coerceIn(0f, 1f)
        return swipeIconMinScale + (swipeIconMaxScale - swipeIconMinScale) * t
    }

    fun swipeCrossedThreshold(
        previous: Float,
        current: Float,
        threshold: Float = swipeThreshold,
    ): Boolean = previous < threshold && current >= threshold

    /** Kept so existing fade delays can still use a short tween when motion is on. */
    fun fadeTween(durationMillis: Int = fadeOut) =
        tween<Float>(durationMillis = durationMillis, easing = emphasizedAccelerate)
}

fun <T> motionSpec(enabled: Boolean, durationMillis: Int = MoneyMotion.medium): AnimationSpec<T> =
    MoneyMotion.spec(enabled, durationMillis)
