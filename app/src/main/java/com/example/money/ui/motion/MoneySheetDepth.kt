package com.example.money.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled

class MoneySheetDepthState {
    var openCount by mutableIntStateOf(0)
        private set

    val isOpen: Boolean get() = openCount > 0

    fun acquire() {
        openCount += 1
    }

    fun release() {
        openCount = (openCount - 1).coerceAtLeast(0)
    }
}

val LocalMoneySheetDepth = staticCompositionLocalOf { MoneySheetDepthState() }

@Composable
fun MoneySheetDepthHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember { MoneySheetDepthState() }
    val motion = systemMotionEnabled(LocalContext.current)
    val open = state.isOpen
    val scale by animateFloatAsState(
        targetValue = MoneyMotionMath.sheetDepthScale(open, motion),
        animationSpec = MoneyMotion.sheetSpec(motion),
        label = "sheetDepthScale",
    )
    val corner by animateFloatAsState(
        targetValue = MoneyMotionMath.sheetDepthCornerDp(open, motion),
        animationSpec = MoneyMotion.effectsSpec(motion),
        label = "sheetDepthCorner",
    )
    CompositionLocalProvider(LocalMoneySheetDepth provides state) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin.Center
                    }
                    .clip(RoundedCornerShape(corner.dp)),
            ) {
                content()
            }
        }
    }
}

@Composable
fun ReportMoneySheetOpen() {
    val state = LocalMoneySheetDepth.current
    DisposableEffect(state) {
        state.acquire()
        onDispose { state.release() }
    }
}

@Composable
fun Modifier.undoMoneySheetDepth(): Modifier {
    val state = LocalMoneySheetDepth.current
    val motion = systemMotionEnabled(LocalContext.current)
    val scale by animateFloatAsState(
        targetValue = MoneyMotionMath.sheetDepthScale(state.isOpen, motion),
        animationSpec = MoneyMotion.sheetSpec(motion),
        label = "undoSheetDepth",
    )
    return this.graphicsLayer {
        if (scale > 0f && scale != 1f) {
            scaleX = 1f / scale
            scaleY = 1f / scale
            transformOrigin = TransformOrigin.Center
        }
    }
}
