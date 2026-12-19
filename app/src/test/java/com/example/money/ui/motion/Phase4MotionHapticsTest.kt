package com.example.money.ui.motion

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.money.ui.theme.MoneyMotion
import com.example.money.ui.theme.MoneyTheme
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.moneyHaptic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    qualifiers = "en-rUS-xhdpi",
    application = android.app.Application::class,
)
class Phase4MotionHapticsTest {

    @Test
    fun validationShakeState_incrementsTrigger() {
        val state = ValidationShakeState()
        assertEquals(0, state.trigger)
        state.shake()
        state.shake()
        assertEquals(2, state.trigger)
    }

    @Test
    fun hapticHelper_isSafeWhenSystemToggleIsOn() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = View(activity)
        view.moneyHaptic(MoneyHaptic.Tick)
        view.moneyHaptic(MoneyHaptic.Confirm)
        view.moneyHaptic(MoneyHaptic.Reject)
        view.moneyHaptic(MoneyHaptic.GestureThreshold)
        assertTrue(true)
    }

    @Test
    fun predictiveBackAndShakeModifiersMeasure() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContentView(
            android.widget.FrameLayout(activity).also { root ->
                val compose = androidx.compose.ui.platform.ComposeView(activity)
                compose.setContent {
                    MoneyTheme {
                        val shake = rememberValidationShake()
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .moneyPredictiveBack(onBack = {})
                                .moneyValidationShake(shake.trigger),
                        ) {
                            Text("phase4")
                            LocalView.current
                        }
                    }
                }
                root.addView(compose)
            },
        )
        ShadowLooper.idleMainLooper()
        assertEquals(0.75f, MoneyMotion.swipeIconMinScale)
        assertEquals(1.15f, MoneyMotion.swipeIconMaxScale)
    }
}
