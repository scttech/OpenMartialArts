package com.scttech.android.kotlin.openmartialarts.data

import kotlinx.coroutines.flow.Flow

/** The techniques this person has checked off as learned, identified by video file name. */
interface LearnedRepository {
    val learned: Flow<Set<String>>

    suspend fun setLearned(video: String, learned: Boolean)
}
