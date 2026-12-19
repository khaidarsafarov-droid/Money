package com.example.money.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.moneyHaptic
import com.example.money.ui.util.systemMotionEnabled

class ValidationShakeState {
    var trigger by mutableIntStateOf(0)
        private set

    fun shake() {
        trigger += 1
    }
}

@Composable
fun rememberValidationShake(): ValidationShakeState = remember { ValidationShakeState() }

fun validationShakeOffset(progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return when {
        t < 0.2f -> 10f * (t / 0.2f)
        t < 0.4f -> 10f - 20f * ((t - 0.2f) / 0.2f)
        t < 0.6f -> -10f + 16f * ((t - 0.4f) / 0.2f)
        t < 0.8f -> 6f - 10f * ((t - 0.6f) / 0.2f)
        else -> -4f + 4f * ((t - 0.8f) / 0.2f)
    }
}

@Composable
fun Modifier.moneyValidationShake(trigger: Int): Modifier {
    val motion = systemMotionEnabled(LocalContext.current)
    val view = LocalView.current
    val offset = remember { Animatable(0f) }
    LaunchedEffect(trigger, motion) {
        if (trigger <= 0) {
            offset.snapTo(0f)
            return@LaunchedEffect
        }
        view.moneyHaptic(MoneyHaptic.Reject)
        if (!motion) {
            offset.snapTo(0f)
            return@LaunchedEffect
        }
        offset.snapTo(0f)
        offset.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 280
                0f at 0
                10f at 40
                -10f at 90
                6f at 140
                -4f at 190
                0f at 280
            },
        )
    }
    return this.graphicsLayer { translationX = offset.value }
}
