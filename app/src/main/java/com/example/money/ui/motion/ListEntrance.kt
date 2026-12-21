package com.example.money.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled
import kotlinx.coroutines.delay

class ListEntranceState(
    val play: Boolean,
    val finished: Boolean,
) {
    private val seen = mutableSetOf<Int>()

    fun consume(index: Int): Boolean {
        if (!play || finished) return false
        return seen.add(index)
    }
}

@Composable
fun rememberListEntrance(key: Any? = Unit): ListEntranceState {
    val motion = systemMotionEnabled(LocalContext.current)
    var finished by remember(key) { mutableStateOf(!motion) }
    LaunchedEffect(key, motion) {
        if (!motion) {
            finished = true
            return@LaunchedEffect
        }
        if (!finished) {
            delay(MoneyMotionMath.staggerWindowMs(true).toLong())
            finished = true
        }
    }
    return remember(key, motion, finished) {
        ListEntranceState(play = motion && !finished, finished = finished)
    }
}

@Composable
fun Modifier.listEntrance(
    index: Int,
    state: ListEntranceState,
): Modifier {
    val motion = systemMotionEnabled(LocalContext.current)
    val density = LocalDensity.current
    val animate = remember(state, index) { state.consume(index) }
    val progress = remember(state, index) { Animatable(if (animate && motion) 0f else 1f) }
    LaunchedEffect(animate, motion, index) {
        if (!animate || !motion) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        delay(MoneyMotionMath.staggerDelayMs(index, true).toLong())
        progress.animateTo(1f, MoneyMotion.spatialSpec(true))
    }
    val travelPx = MoneyMotionMath.staggerTravelDp * density.density
    return this.graphicsLayer {
        val shown = if (state.finished) 1f else progress.value
        alpha = MoneyMotionMath.staggerAlpha(shown, motion)
        translationY = (1f - shown) * travelPx
    }
}
