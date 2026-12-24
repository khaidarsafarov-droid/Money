package com.example.money.ui.premium

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.money.domain.premium.PaywallSource

val LocalOpenPaywall = staticCompositionLocalOf<(PaywallSource) -> Unit> { {} }
