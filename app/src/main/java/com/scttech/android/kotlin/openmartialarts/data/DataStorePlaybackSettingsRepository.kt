package com.scttech.android.kotlin.openmartialarts.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.scttech.android.kotlin.openmartialarts.model.PlaybackSettings
import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playbackStore: DataStore<Preferences> by preferencesDataStore("playback")
private val loopKey = booleanPreferencesKey("loop")
private val speedKey = floatPreferencesKey("speed")
private const val SECTION_PREFIX = "section:"

/** Remembers playback settings on the device. */
class DataStorePlaybackSettingsRepository(context: Context) : PlaybackSettingsRepository {
    private val store = context.applicationContext.playbackStore

    override val settings: Flow<PlaybackSettings> = store.data.map {
        PlaybackSettings(loop = it[loopKey] ?: false, speed = it[speedKey] ?: PlaybackSettings.NORMAL_SPEED)
    }

    override suspend fun setLoop(loop: Boolean) {
        store.edit { it[loopKey] = loop }
    }

    override suspend fun setSpeed(speed: Float) {
        store.edit { it[speedKey] = speed }
    }

    override val sections: Flow<Map<String, SavedSection>> = store.data.map { preferences ->
        preferences.asMap().mapNotNull { (key, value) ->
            val section = (value as? String)?.let(SavedSection::decode)
            if (key.name.startsWith(SECTION_PREFIX) && section != null) {
                key.name.removePrefix(SECTION_PREFIX) to section
            } else {
                null
            }
        }.toMap()
    }

    override suspend fun setSection(video: String, section: SavedSection) {
        store.edit { it[stringPreferencesKey(SECTION_PREFIX + video)] = section.encode() }
    }
}
