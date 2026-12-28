package com.example.money.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val MoneyShapes = Shapes(
    extraSmall = RoundedCornerShape(MoneyRadius.xs),
    small = RoundedCornerShape(MoneyRadius.sm),
    medium = RoundedCornerShape(MoneyRadius.md),
    large = RoundedCornerShape(MoneyRadius.lg),
    extraLarge = RoundedCornerShape(MoneyRadius.xl),
)

val LocalMoneyDarkTheme = staticCompositionLocalOf { false }

@Composable
fun MoneyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        shapes = MoneyShapes,
    ) {
        CompositionLocalProvider(
            LocalMoneyExtraColors provides scheme.toMoneyExtraColors(darkTheme),
            LocalMoneyDarkTheme provides darkTheme,
            content = content,
        )
    }
}
