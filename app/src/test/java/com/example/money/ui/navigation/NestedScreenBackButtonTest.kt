package com.example.money.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.money.settings.AppearanceSettings
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.settings.AppearanceSettingsContent
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-xhdpi", application = android.app.Application::class)
class NestedScreenBackButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nestedScaffoldsExposeAWorkingBackButton() {
        var backs = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                MoneyScreenScaffold(
                    title = "Язык",
                    onBack = { backs += 1 },
                ) {
                    Text("content")
                }
            }
        }
        composeRule.onNodeWithContentDescription("Назад").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun appearanceSettingsShowsBackButton() {
        var backs = 0
        composeRule.setContent {
            MoneyTheme(dynamicColor = false) {
                AppearanceSettingsContent(
                    settings = AppearanceSettings(),
                    writeError = false,
                    dynamicColorSupported = true,
                    onBack = { backs += 1 },
                    onThemeMode = {},
                    onDynamicColor = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Назад").performClick()
        assertEquals(1, backs)
    }
}
