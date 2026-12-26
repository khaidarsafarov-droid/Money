package com.example.money.data.backup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackupDeviceStateStoreTest {

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val mutex = Mutex()
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            mutex.withLock {
                val updated = transform(state.value)
                state.value = updated
                updated
            }
    }

    private lateinit var store: BackupDeviceStateStore

    @Before
    fun setUp() {
        store = BackupDeviceStateStore(InMemoryPreferencesDataStore())
    }

    @Test
    fun settingsAreDeviceLocalAndPersistEveryAutomaticBackupStatusField() = runBlocking {
        assertEquals(BackupDeviceState(), store.settings.first())

        store.update { it.copy(automaticBackupEnabled = true, wifiOnly = false) }
        store.recordBackupError(BackupErrorCode.NETWORK, 100L)
        store.requireGoogleReconnect(200L)

        val failed = store.settings.first()
        assertTrue(failed.automaticBackupEnabled)
        assertFalse(failed.wifiOnly)
        assertTrue(failed.reconnectRequired)
        assertEquals(BackupErrorCode.AUTHORIZATION, failed.lastError)
        assertEquals(200L, failed.lastErrorAtEpochMillis)

        store.recordBackupSuccess(BackupProvider.GOOGLE_DRIVE, "money-backup-test", 300L)

        val successful = store.settings.first()
        assertEquals(300L, successful.lastSuccessAtEpochMillis)
        assertEquals(BackupProvider.GOOGLE_DRIVE, successful.lastSuccessProvider)
        assertEquals("money-backup-test", successful.lastSuccessFileName)
        assertFalse(successful.reconnectRequired)
        assertNull(successful.lastError)
        assertNull(successful.lastErrorAtEpochMillis)
    }
}
