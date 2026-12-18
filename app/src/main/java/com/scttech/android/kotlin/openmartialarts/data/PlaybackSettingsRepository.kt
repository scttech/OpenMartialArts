package com.scttech.android.kotlin.openmartialarts.data

import com.scttech.android.kotlin.openmartialarts.model.PlaybackSettings
import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import kotlinx.coroutines.flow.Flow

interface PlaybackSettingsRepository {
    val settings: Flow<PlaybackSettings>

    suspend fun setLoop(loop: Boolean)

    suspend fun setSpeed(speed: Float)

    /** Repeat sections by video file name. */
    val sections: Flow<Map<String, SavedSection>>

    suspend fun setSection(video: String, section: SavedSection)
}
