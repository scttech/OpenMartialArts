package com.scttech.android.kotlin.openmartialarts.data

import kotlinx.coroutines.flow.Flow

/** This person's own record of training, by video file name. */
interface JournalRepository {
    val notes: Flow<Map<String, String>>

    /** A blank [note] removes it. */
    suspend fun setNote(video: String, note: String)

    /** Newest first. */
    val recent: Flow<List<String>>

    suspend fun addRecent(video: String)

    /** Name of the location this person trains at, if they've said. */
    val homeLocation: Flow<String?>

    suspend fun setHomeLocation(name: String?)
}
