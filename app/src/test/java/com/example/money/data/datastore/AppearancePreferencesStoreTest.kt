package com.example.money.data.datastore

import android.content.Context
import com.example.money.settings.AppearanceSettings
import com.example.money.settings.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AppearancePreferencesStoreTest {

    private lateinit var context: Context
    private lateinit var store: MoneyPreferencesStore

    @Before
    fun setUp() = runBlocking {
        context = RuntimeEnvironment.getApplication()
        store = MoneyPreferencesStore(context)
        store.clearAll()
    }

    @Test
    fun appearanceDefaultsThenPersistsThemeAndDynamicColor() = runBlocking {
        val defaults = store.appearanceSettings.first()
        assertEquals(AppearanceSettings(), defaults)
        assertTrue(defaults.dynamicColor)

        store.updateAppearanceSettings {
            it.copy(themeMode = ThemeMode.DARK, dynamicColor = false)
        }

        val stored = store.appearanceSettings.first()
        assertEquals(ThemeMode.DARK, stored.themeMode)
        assertFalse(stored.dynamicColor)
    }
}
