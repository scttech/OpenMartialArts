package com.scttech.android.kotlin.openmartialarts.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.favoritesStore: DataStore<Preferences> by preferencesDataStore("favorites")
private val videosKey = stringSetPreferencesKey("videos")

/** Keeps favorites on the device. */
class DataStoreFavoritesRepository(context: Context) : FavoritesRepository {
    private val store = context.applicationContext.favoritesStore

    override val favorites: Flow<Set<String>> = store.data.map { it[videosKey].orEmpty() }

    override suspend fun setFavorite(video: String, favorite: Boolean) {
        store.edit {
            val current = it[videosKey].orEmpty()
            it[videosKey] = if (favorite) current + video else current - video
        }
    }
}
