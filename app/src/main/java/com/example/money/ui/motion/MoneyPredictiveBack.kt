package com.example.money.ui.motion

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException

fun predictiveBackScale(progress: Float): Float =
    1f - 0.08f * progress.coerceIn(0f, 1f)

fun predictiveBackTranslation(progress: Float, widthPx: Float): Float =
    widthPx * 0.12f * progress.coerceIn(0f, 1f)

@Composable
fun Modifier.moneyPredictiveBack(
    enabled: Boolean = true,
    onBack: () -> Unit,
): Modifier {
    val back = remember { Animatable(0f) }
    val currentOnBack by rememberUpdatedState(onBack)
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { event -> back.snapTo(event.progress) }
            back.snapTo(0f)
            currentOnBack()
        } catch (cancelled: CancellationException) {
            back.animateTo(0f)
            throw cancelled
        }
    }
    return this.graphicsLayer {
        val gesture = back.value.coerceIn(0f, 1f)
        translationX = predictiveBackTranslation(gesture, size.width)
        val scale = predictiveBackScale(gesture)
        scaleX = scale
        scaleY = scale
        alpha = 1f - gesture * 0.12f
    }
}
