package com.example.money.ui.motion

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.theme.MoneyRadius
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic
import com.example.money.ui.util.systemMotionEnabled

@Composable
fun MoneyLiquidSwitcher(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (labels.isEmpty()) return
    val motion = systemMotionEnabled(LocalContext.current)
    val haptic = rememberMoneyHaptic()
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableIntStateOf(0) }
    val count = labels.size
    val index = MoneyMotionMath.liquidIndex(selectedIndex, count)
    val targetOffset = with(density) {
        MoneyMotionMath.liquidOffsetPx(index, count, trackWidthPx.toFloat()).toDp()
    }
    val targetWidth = with(density) {
        MoneyMotionMath.liquidWidthPx(count, trackWidthPx.toFloat()).toDp()
    }
    val pillOffset by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = MoneyMotion.spatialSpec(motion),
        label = "liquidPillOffset",
    )
    val pillWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = MoneyMotion.spatialSpec(motion),
        label = "liquidPillWidth",
    )
    val shape = RoundedCornerShape(MoneyRadius.lg)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp)
            .onSizeChanged { trackWidthPx = it.width },
    ) {
        if (trackWidthPx > 0) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillOffset.roundToPx(), 0) }
                    .width(pillWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(MoneyRadius.md))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEachIndexed { itemIndex, label ->
                val selected = itemIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(MoneyRadius.md))
                        .clickable(role = Role.Tab) {
                            if (itemIndex != index) {
                                haptic(MoneyHaptic.Tick)
                                onSelected(itemIndex)
                            }
                        }
                        .semantics {
                            role = Role.Tab
                            this.selected = selected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
        }
    }
}
