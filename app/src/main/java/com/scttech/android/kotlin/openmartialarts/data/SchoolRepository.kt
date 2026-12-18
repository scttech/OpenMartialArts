package com.scttech.android.kotlin.openmartialarts.data

/** Where the school's configuration and videos come from. Cloud hosting would be another implementation. */
interface SchoolRepository {
    suspend fun load(): LoadResult

    /** A playable URI for a technique's video file name. */
    fun videoUri(video: String): String
}

sealed interface LoadResult {
    data class Loaded(val library: Library) : LoadResult
    data class Failed(val problems: List<SchoolProblem>) : LoadResult
}
