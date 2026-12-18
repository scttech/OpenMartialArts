package com.scttech.android.kotlin.openmartialarts.data

import kotlinx.coroutines.flow.Flow

/** The techniques this person has starred, identified by video file name. */
interface FavoritesRepository {
    val favorites: Flow<Set<String>>

    suspend fun setFavorite(video: String, favorite: Boolean)
}
