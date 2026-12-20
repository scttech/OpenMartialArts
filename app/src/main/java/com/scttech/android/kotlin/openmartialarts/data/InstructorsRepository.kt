package com.scttech.android.kotlin.openmartialarts.data

import com.scttech.android.kotlin.openmartialarts.model.Instructor
import kotlinx.coroutines.flow.Flow

/** A file for the camera to record into: its [name] to remember it by, and the [uri] to hand over. */
data class Recording(val name: String, val uri: String)

/** Instructor profiles changed in the app, and the introductions recorded on this device. */
interface InstructorsRepository {
    val edits: Flow<List<Instructor>>

    /** Saves these, replacing any earlier edit of the same people. Others are kept. */
    suspend fun put(instructors: List<Instructor>)

    fun newRecording(): Recording

    /** Null if [video] wasn't recorded on this device. */
    fun playbackUri(video: String): String?

    /** For handing a recording to another app. Null if [video] wasn't recorded on this device. */
    fun shareUri(video: String): String?

    /** Deletes recordings that no saved profile uses, such as ones replaced or discarded. */
    suspend fun deleteUnusedRecordings()
}

fun List<Instructor>.instructorsReplacedBy(changes: List<Instructor>): List<Instructor> {
    val keys = changes.map { it.key }.toSet()
    return filterNot { it.key in keys } + changes
}

/** This library with the profiles changed in the app laid over the school's. */
fun Library.withInstructors(edits: List<Instructor>): Library {
    val byKey = edits.associateBy { it.key }
    val known = school.instructors.map { it.key }.toSet()
    val merged = school.instructors.map { byKey[it.key] ?: it } + edits.filterNot { it.key in known }
    return copy(school = school.copy(instructors = merged.filterNot { it.removed }))
}
