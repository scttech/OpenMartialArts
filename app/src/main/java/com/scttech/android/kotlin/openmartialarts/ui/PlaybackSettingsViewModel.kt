package com.scttech.android.kotlin.openmartialarts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openmartialarts.data.PlaybackSettingsRepository
import com.scttech.android.kotlin.openmartialarts.model.PlaybackSettings
import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaybackSettingsViewModel(private val repository: PlaybackSettingsRepository) : ViewModel() {
    /** Null until the saved settings have been read. */
    val settings: StateFlow<PlaybackSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    /** Null until read, like [settings]. */
    val sections: StateFlow<Map<String, SavedSection>?> = repository.sections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    fun setSection(video: String, section: SavedSection) {
        viewModelScope.launch { repository.setSection(video, section) }
    }

    fun setLoop(loop: Boolean) {
        viewModelScope.launch { repository.setLoop(loop) }
    }

    fun setSpeed(speed: Float) {
        viewModelScope.launch { repository.setSpeed(speed) }
    }
}
