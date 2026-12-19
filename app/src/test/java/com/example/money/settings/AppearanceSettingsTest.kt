package com.example.money.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceSettingsTest {

    @Test
    fun themeModeFromStoredParsesKnownValues() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStored("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("SYSTEM"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("unknown"))
    }

    @Test
    fun themeModeResolvesAgainstSystem() {
        assertTrue(ThemeMode.SYSTEM.resolveDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.resolveDark(systemDark = false))
        assertFalse(ThemeMode.LIGHT.resolveDark(systemDark = true))
        assertTrue(ThemeMode.DARK.resolveDark(systemDark = false))
    }

    @Test
    fun defaultsEnableDynamicColorAndSystemTheme() {
        val settings = AppearanceSettings()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertTrue(settings.dynamicColor)
    }

    @Test
    fun dynamicColorRequiresAndroid12() {
        assertFalse(dynamicColorAvailable(30))
        assertTrue(dynamicColorAvailable(31))
        assertTrue(dynamicColorAvailable(36))
    }
}
