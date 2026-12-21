package com.example.money.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic
import com.example.money.ui.util.systemMotionEnabled
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PeakEndCelebration(
    title: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = systemMotionEnabled(LocalContext.current)
    val haptic = rememberMoneyHaptic()
    val progress = remember { Animatable(if (motion) 0f else 1f) }
    val checkScale = remember { Animatable(if (motion) 0.4f else 1f) }
    val particles = MoneyMotionMath.celebrationParticleCount(motion)
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        Color(0xFFFFC857),
    )
    LaunchedEffect(motion) {
        haptic(MoneyHaptic.Confirm)
        if (!motion) {
            delay(280)
            onFinished()
            return@LaunchedEffect
        }
        checkScale.animateTo(1f, MoneyMotion.springSpec(true))
        progress.animateTo(1f, MoneyMotion.effectsSpec(true))
        delay(MoneyMotionMath.celebrationDurationMs(true).toLong())
        onFinished()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished,
            )
            .semantics { contentDescription = title },
        contentAlignment = Alignment.Center,
    ) {
        if (particles > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = progress.value.coerceIn(0f, 1f)
                val cx = size.width / 2f
                val cy = size.height / 2f
                repeat(particles) { i ->
                    val angle = (i / particles.toFloat()) * (Math.PI * 2.0)
                    val dist = 36f + t * (90f + (i % 5) * 18f)
                    val x = cx + (cos(angle) * dist).toFloat()
                    val y = cy + (sin(angle) * dist).toFloat() - t * 24f
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = (1f - t).coerceIn(0f, 1f)),
                        radius = 5.5f + (i % 3),
                        center = Offset(x, y),
                    )
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        scaleX = checkScale.value
                        scaleY = checkScale.value
                    },
            )
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
