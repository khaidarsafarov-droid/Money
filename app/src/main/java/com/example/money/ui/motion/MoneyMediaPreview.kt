package com.example.money.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.money.R
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled
import kotlinx.coroutines.launch

@Composable
fun MoneyMediaPreview(
    bitmap: ImageBitmap,
    contentDescription: String,
    onDismiss: () -> Unit,
) {
    val motion = systemMotionEnabled(LocalContext.current)
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableFloatStateOf(1f) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    val settle = remember { Animatable(0f) }
    val progress = MoneyMotionMath.swipeDismissProgress(dragPx + settle.value, heightPx)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
                .background(Color.Black.copy(alpha = MoneyMotionMath.swipeDismissBackgroundAlpha(progress)))
                .pointerInput(motion, heightPx) {
                    val tracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = {
                            tracker.resetTracking()
                            scope.launch { settle.snapTo(0f) }
                        },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            dragPx = (dragPx + amount).coerceAtLeast(0f)
                        },
                        onDragEnd = {
                            val velocity = tracker.calculateVelocity().y
                            val current = MoneyMotionMath.swipeDismissProgress(dragPx, heightPx)
                            if (MoneyMotionMath.swipeDismissShouldClose(current, velocity, motion)) {
                                onDismiss()
                            } else {
                                val from = dragPx
                                dragPx = 0f
                                scope.launch {
                                    settle.snapTo(from)
                                    if (motion) {
                                        settle.animateTo(0f, MoneyMotion.spatialSpec(true))
                                    } else {
                                        settle.snapTo(0f)
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            val from = dragPx
                            dragPx = 0f
                            scope.launch {
                                settle.snapTo(from)
                                settle.animateTo(0f, MoneyMotion.spatialSpec(motion))
                            }
                        },
                    )
                },
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .graphicsLayer {
                        translationY = dragPx + settle.value
                        val shown = 1f - progress * 0.08f
                        scaleX = shown
                        scaleY = shown
                    },
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = Color.White,
                )
            }
        }
    }
}
