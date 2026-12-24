package com.example.money.data.datastore

import android.content.Context
import com.example.money.settings.AppMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AppModePreferencesTest {

    private lateinit var context: Context
    private lateinit var store: MoneyPreferencesStore

    @Before
    fun setUp() = runBlocking {
        context = RuntimeEnvironment.getApplication()
        store = MoneyPreferencesStore(context)
        store.clearAll()
    }

    @Test
    fun defaultModeIsPersonalAndBusinessModePersists() = runBlocking {
        assertEquals(AppMode.PERSONAL, store.appMode.first())

        store.setAppMode(AppMode.PROFESSIONAL)
        assertEquals(AppMode.PROFESSIONAL, store.appMode.first())

        val restored = MoneyPreferencesStore(context)
        assertEquals(AppMode.PROFESSIONAL, restored.appMode.first())

        restored.setAppMode(AppMode.PERSONAL)
        assertEquals(AppMode.PERSONAL, restored.appMode.first())
    }
}
