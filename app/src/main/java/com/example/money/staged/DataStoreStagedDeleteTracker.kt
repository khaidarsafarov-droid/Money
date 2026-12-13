package com.example.money.staged

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.stagedDeleteDataStore by preferencesDataStore(name = "staged_deletes")

class DataStoreStagedDeleteTracker(
    context: Context,
) : StagedDeleteTracker {
    private val dataStore = context.applicationContext.stagedDeleteDataStore

    override suspend fun save(records: List<StagedDeleteRecord>) {
        dataStore.edit { prefs ->
            val encoded = encodeStagedDeletes(records)
            if (encoded.isEmpty()) {
                prefs.remove(KEY)
            } else {
                prefs[KEY] = encoded
            }
        }
    }

    override suspend fun load(): List<StagedDeleteRecord> {
        val raw = dataStore.data.first()[KEY].orEmpty()
        return decodeStagedDeletes(raw)
    }

    private companion object {
        val KEY = stringPreferencesKey("pending")
    }
}
