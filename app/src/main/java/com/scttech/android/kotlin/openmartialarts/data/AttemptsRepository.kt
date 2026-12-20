package com.scttech.android.kotlin.openmartialarts.data

/**
 * A person's own videos of techniques, one each, for comparing with the school's. They stay on the device.
 * Techniques are identified by their main video.
 */
interface AttemptsRepository {
    /** Where to play the saved attempt from, or null if there's none. */
    suspend fun find(technique: String): String?

    fun newRecording(): Recording

    /** Makes a finished [recording] the technique's attempt, replacing any earlier one. */
    suspend fun keep(technique: String, recording: String)

    /** Saves a copy of a video chosen from elsewhere on the device. */
    suspend fun copy(technique: String, source: String)

    suspend fun delete(technique: String)
}
