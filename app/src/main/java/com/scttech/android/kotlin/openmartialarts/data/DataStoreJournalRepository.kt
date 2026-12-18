package com.scttech.android.kotlin.openmartialarts.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.scttech.android.kotlin.openmartialarts.model.watched
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.journalStore: DataStore<Preferences> by preferencesDataStore("journal")
private const val NOTE_PREFIX = "note:"

/** File names can't hold a line break, so one separates them. */
private val recentKey = stringPreferencesKey("recent")
private const val SEPARATOR = "\n"
private val homeKey = stringPreferencesKey("homeLocation")

/** Keeps notes and history on the device. */
class DataStoreJournalRepository(context: Context) : JournalRepository {
    private val store = context.applicationContext.journalStore

    override val notes: Flow<Map<String, String>> = store.data.map { preferences ->
        preferences.asMap().entries
            .filter { it.key.name.startsWith(NOTE_PREFIX) }
            .associate { it.key.name.removePrefix(NOTE_PREFIX) to it.value.toString() }
    }

    override suspend fun setNote(video: String, note: String) {
        val key = stringPreferencesKey(NOTE_PREFIX + video)
        store.edit { if (note.isBlank()) it.remove(key) else it[key] = note.trim() }
    }

    override val recent: Flow<List<String>> = store.data.map { it.recentVideos() }

    override suspend fun addRecent(video: String) {
        store.edit { it[recentKey] = it.recentVideos().watched(video).joinToString(SEPARATOR) }
    }

    override val homeLocation: Flow<String?> = store.data.map { it[homeKey] }

    override suspend fun setHomeLocation(name: String?) {
        store.edit { if (name == null) it.remove(homeKey) else it[homeKey] = name }
    }

    private fun Preferences.recentVideos(): List<String> =
        this[recentKey].orEmpty().split(SEPARATOR).filter { it.isNotEmpty() }
}
