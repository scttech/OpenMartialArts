package com.scttech.android.kotlin.openmartialarts.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.learnedStore: DataStore<Preferences> by preferencesDataStore("learned")
private val videosKey = stringSetPreferencesKey("videos")

/** Keeps test progress on the device. */
class DataStoreLearnedRepository(context: Context) : LearnedRepository {
    private val store = context.applicationContext.learnedStore

    override val learned: Flow<Set<String>> = store.data.map { it[videosKey].orEmpty() }

    override suspend fun setLearned(video: String, learned: Boolean) {
        store.edit {
            val current = it[videosKey].orEmpty()
            it[videosKey] = if (learned) current + video else current - video
        }
    }
}
