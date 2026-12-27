package com.gramophone.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gramophone.app.data.model.RecentEntry
import com.gramophone.app.data.model.RecentItemType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.gramophoneDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gramophone_preferences",
)

interface ThemePreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val recentEntries: Flow<List<RecentEntry>>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun recordRecent(type: RecentItemType, itemId: Long)
}

class DataStoreThemePreferencesRepository(
    context: Context,
) : ThemePreferencesRepository {

    private val dataStore = context.applicationContext.gramophoneDataStore
    private val json = Json { ignoreUnknownKeys = true }

    override val themeMode: Flow<ThemeMode> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            ThemeMode.fromStorageKey(preferences[THEME_MODE_KEY])
        }

    override val recentEntries: Flow<List<RecentEntry>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val raw = preferences[RECENT_ENTRIES_KEY] ?: return@map emptyList()
            runCatching { json.decodeFromString<List<RecentEntry>>(raw) }.getOrDefault(emptyList())
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.storageKey
        }
    }

    override suspend fun recordRecent(type: RecentItemType, itemId: Long) {
        val now = System.currentTimeMillis()
        dataStore.edit { preferences ->
            val current = preferences[RECENT_ENTRIES_KEY]
                ?.let { raw -> runCatching { json.decodeFromString<List<RecentEntry>>(raw) }.getOrNull() }
                .orEmpty()
            val updated = buildList {
                add(RecentEntry(type = type.name, itemId = itemId, timestampMs = now))
                addAll(current.filterNot { it.type == type.name && it.itemId == itemId })
            }.take(MAX_RECENT_ENTRIES)
            preferences[RECENT_ENTRIES_KEY] = json.encodeToString(updated)
        }
    }

    private companion object {
        val THEME_MODE_KEY = stringPreferencesKey("gramophone_theme")
        val RECENT_ENTRIES_KEY = stringPreferencesKey("gramophone_recently_played")
        const val MAX_RECENT_ENTRIES = 60
    }
}
