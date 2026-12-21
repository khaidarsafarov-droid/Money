package com.example.money.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.util.systemMotionEnabled

@Composable
fun SearchResultMotion(
    searchKey: Any,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = systemMotionEnabled(LocalContext.current)
    AnimatedContent(
        targetState = searchKey,
        modifier = modifier,
        transitionSpec = {
            if (!motion) {
                fadeIn(MoneyMotion.effectsSpec(false)) togetherWith fadeOut(MoneyMotion.effectsSpec(false))
            } else {
                fadeIn(MoneyMotion.effectsSpec(true)) togetherWith fadeOut(MoneyMotion.effectsSpec(true))
            }
        },
        label = "searchResults",
    ) { state ->
        key(state) {
            content()
        }
    }
}
