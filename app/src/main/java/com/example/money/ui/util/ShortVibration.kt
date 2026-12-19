package com.example.money.ui.util

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

enum class HapticStrength {
    LIGHT,
    MEDIUM,
}

fun vibrateShort(context: Context) {
    vibrate(context, HapticStrength.MEDIUM)
}

fun vibrateLight(context: Context) {
    vibrate(context, HapticStrength.LIGHT)
}

fun withLightHaptic(
    context: Context,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
): (Boolean) -> Unit = { checked ->
    if (enabled) vibrateLight(context)
    onCheckedChange(checked)
}

fun vibrate(context: Context, strength: HapticStrength) {
    if (!systemHapticsEnabled(context)) return
    val vibrator = systemVibrator(context) ?: return
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val effect = if (strength == HapticStrength.LIGHT) {
            VibrationEffect.EFFECT_TICK
        } else {
            VibrationEffect.EFFECT_CLICK
        }
        vibrator.vibrate(VibrationEffect.createPredefined(effect))
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val duration = if (strength == HapticStrength.LIGHT) 12L else 28L
        val amplitude = if (vibrator.hasAmplitudeControl()) {
            if (strength == HapticStrength.LIGHT) 48 else 140
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(if (strength == HapticStrength.LIGHT) 12L else 28L)
    }
}

@Suppress("DEPRECATION")
internal fun systemHapticsEnabled(context: Context): Boolean = try {
    Settings.System.getInt(
        context.contentResolver,
        Settings.System.HAPTIC_FEEDBACK_ENABLED,
        1,
    ) == 1
} catch (_: RuntimeException) {
    true
}

internal fun systemMotionEnabled(context: Context): Boolean = try {
    val resolver = context.contentResolver
    val animator = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    val transition = Settings.Global.getFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
    animator > 0f && transition > 0f
} catch (_: RuntimeException) {
    true
}

enum class MoneyHaptic {
    Confirm,
    Reject,
    ClockTick,
    Tick,
    GestureThreshold,
    LongPress,
}

@SuppressLint("InlinedApi")
fun hapticConstant(kind: MoneyHaptic, sdk: Int): Int = when (kind) {
    MoneyHaptic.Confirm ->
        if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
    MoneyHaptic.Reject ->
        if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
    MoneyHaptic.ClockTick -> HapticFeedbackConstants.CLOCK_TICK
    MoneyHaptic.Tick ->
        if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
    MoneyHaptic.GestureThreshold -> when {
        sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
        sdk >= Build.VERSION_CODES.R -> HapticFeedbackConstants.GESTURE_START
        else -> HapticFeedbackConstants.VIRTUAL_KEY
    }
    MoneyHaptic.LongPress -> HapticFeedbackConstants.LONG_PRESS
}

fun View.moneyHaptic(kind: MoneyHaptic) {
    if (!systemHapticsEnabled(context)) return
    performHapticFeedback(hapticConstant(kind, Build.VERSION.SDK_INT))
}

@Composable
fun rememberMoneyHaptic(): (MoneyHaptic) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { kind -> view.moneyHaptic(kind) }
    }
}

@Composable
fun hapticClick(
    kind: MoneyHaptic = MoneyHaptic.Tick,
    onClick: () -> Unit,
): () -> Unit {
    val haptic = rememberMoneyHaptic()
    return {
        haptic(kind)
        onClick()
    }
}

private fun systemVibrator(context: Context): Vibrator? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}
