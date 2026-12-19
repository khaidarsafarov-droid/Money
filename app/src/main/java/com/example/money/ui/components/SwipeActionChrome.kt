package com.example.money.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.moneyHaptic
import com.example.money.ui.util.systemMotionEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeActionChrome(
    state: SwipeToDismissBoxState,
    icon: ImageVector,
    label: String,
    contentColor: Color,
) {
    val motion = systemMotionEnabled(LocalContext.current)
    val view = LocalView.current
    val progress = swipeProgress(state)
    var previous by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(progress, state.targetValue) {
        if (MoneyMotion.swipeCrossedThreshold(previous, progress) ||
            (state.targetValue != SwipeToDismissBoxValue.Settled && previous < MoneyMotion.swipeThreshold)
        ) {
            view.moneyHaptic(MoneyHaptic.GestureThreshold)
        }
        previous = progress
    }
    val targetScale = if (state.targetValue != SwipeToDismissBoxValue.Settled) {
        MoneyMotion.swipeIconMaxScale
    } else {
        MoneyMotion.swipeActionScale(progress)
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = MoneyMotion.springSpec(motion),
        label = "swipeIconScale",
    )
    if (label.isNotBlank()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.scale(scale),
            )
            Text(
                text = label,
                color = contentColor,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
internal fun swipeProgress(state: SwipeToDismissBoxState): Float {
    val fromApi = runCatching { state.progress }.getOrNull()
    if (fromApi != null && fromApi.isFinite()) return fromApi.coerceIn(0f, 1f)
    val offset = runCatching { state.requireOffset() }.getOrDefault(0f)
    return (kotlin.math.abs(offset) / 240f).coerceIn(0f, 1f)
}
