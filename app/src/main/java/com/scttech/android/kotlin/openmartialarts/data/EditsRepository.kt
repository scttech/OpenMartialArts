package com.scttech.android.kotlin.openmartialarts.data

import com.scttech.android.kotlin.openmartialarts.model.Technique
import kotlinx.coroutines.flow.Flow

/** Technique details changed in the app, at most one per video. They take priority over school.json. */
interface EditsRepository {
    val edits: Flow<List<Technique>>

    /** Saves these, replacing any earlier edit of the same videos. Others are kept. */
    suspend fun put(techniques: List<Technique>)
}

fun List<Technique>.replacedBy(changes: List<Technique>): List<Technique> {
    val videos = changes.map { it.video }.toSet()
    return filterNot { it.video in videos } + changes
}
