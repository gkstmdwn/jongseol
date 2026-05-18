package com.example.privacygalleryscanner.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.privacygalleryscanner.core.Constants
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.scanStatePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = Constants.SCAN_STATE_DATASTORE_NAME,
)

class ScanStateDataStore(
    private val context: Context,
) {
    private object Keys {
        val LastMediaId = longPreferencesKey("last_media_id")
    }

    val lastMediaId: Flow<Long> = context.scanStatePreferencesDataStore.data
        .catch { throwable ->
            if (throwable is IOException) {
                emit(emptyPreferences())
            } else {
                throw throwable
            }
        }
        .map { preferences -> preferences[Keys.LastMediaId] ?: 0L }

    suspend fun setLastMediaId(mediaId: Long) {
        context.scanStatePreferencesDataStore.edit { preferences ->
            preferences[Keys.LastMediaId] = mediaId
        }
    }
}
