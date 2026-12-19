package com.example.money.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled

private val sharedClip = RoundedCornerShape(24.dp)

val LocalMoneySharedTransition = compositionLocalOf<SharedTransitionScope?> { null }

val LocalMoneyVisibility = compositionLocalOf<AnimatedVisibilityScope?> { null }

@Composable
fun Modifier.moneySharedBounds(
    key: Any,
    remeasure: Boolean = false,
): Modifier {
    val shared = LocalMoneySharedTransition.current ?: return this
    val visibility = LocalMoneyVisibility.current ?: return this
    if (!systemMotionEnabled(LocalContext.current)) return this
    val spec = MoneyMotion.spatialSpec<Rect>(true)
    return with(shared) {
        this@moneySharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ -> spec },
            resizeMode = if (remeasure) {
                ResizeMode.RemeasureToBounds
            } else {
                ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.Center)
            },
            clipInOverlayDuringTransition = OverlayClip(sharedClip),
        )
    }
}

fun goalSharedKey(goalId: Long): String = "goal-detail-$goalId"

fun debtCardSharedKey(debtorId: Long): String = "debt-card-$debtorId"

fun debtorAvatarSharedKey(debtorId: Long): String = "debtor-$debtorId"

const val HOME_ADD_FAB_SHARED_KEY = "home-add-fab"

@Composable
fun MoneySharedHost(content: @Composable () -> Unit) {
    if (LocalMoneySharedTransition.current != null) {
        content()
        return
    }
    SharedTransitionLayout {
        CompositionLocalProvider(LocalMoneySharedTransition provides this) {
            content()
        }
    }
}
