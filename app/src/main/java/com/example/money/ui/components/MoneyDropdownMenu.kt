package com.example.money.ui.components

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled

@Composable
fun MoneyDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = systemMotionEnabled(LocalContext.current)
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded
    val transition = rememberTransition(expandedState, label = "moneyDropdown")
    val scale by transition.animateFloat(
        transitionSpec = { MoneyMotion.spatialSpec(motion) },
        label = "dropdownScale",
    ) { shown -> if (shown) 1f else 0.92f }
    val alpha by transition.animateFloat(
        transitionSpec = { MoneyMotion.effectsSpec(motion) },
        label = "dropdownAlpha",
    ) { shown -> if (shown) 1f else 0f }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.graphicsLayer {
            scaleX = if (motion) scale else 1f
            scaleY = if (motion) scale else 1f
            this.alpha = if (motion) alpha else 1f
            transformOrigin = TransformOrigin(0.15f, 0f)
        },
        offset = offset,
        content = content,
    )
}
