package com.scttech.android.kotlin.openmartialarts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.EditsRepository
import com.scttech.android.kotlin.openmartialarts.data.FavoritesRepository
import com.scttech.android.kotlin.openmartialarts.data.InstructorsRepository
import com.scttech.android.kotlin.openmartialarts.data.JournalRepository
import com.scttech.android.kotlin.openmartialarts.data.LearnedRepository
import com.scttech.android.kotlin.openmartialarts.data.Library
import com.scttech.android.kotlin.openmartialarts.data.LoadResult
import com.scttech.android.kotlin.openmartialarts.data.Recording
import com.scttech.android.kotlin.openmartialarts.data.SchoolProblem
import com.scttech.android.kotlin.openmartialarts.data.SchoolRepository
import com.scttech.android.kotlin.openmartialarts.data.withEdits
import com.scttech.android.kotlin.openmartialarts.data.withInstructors
import com.scttech.android.kotlin.openmartialarts.model.Instructor
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.TechniqueFilter
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Failed(val problems: List<SchoolProblem>) : LibraryUiState
    data class Ready(
        val library: Library,
        val filter: TechniqueFilter = TechniqueFilter(),
        val favorites: Set<String> = emptySet(),
        val learned: Set<String> = emptySet(),
        val notes: Map<String, String> = emptyMap(),
        val recent: List<String> = emptyList(),
        val homeLocation: String? = null,
    ) : LibraryUiState {
        val visible: List<Technique>
            get() = library.techniques.filter {
                filter.matches(it) && (!filter.favoritesOnly || it.video in favorites)
            }
    }
}

class LibraryViewModel(
    private val repository: SchoolRepository,
    private val editsRepository: EditsRepository,
    private val favoritesRepository: FavoritesRepository,
    private val learnedRepository: LearnedRepository,
    private val journalRepository: JournalRepository,
    private val instructorsRepository: InstructorsRepository,
) : ViewModel() {
    private val state = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState: StateFlow<LibraryUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            when (val result = repository.load()) {
                is LoadResult.Loaded -> showWithEdits(result.library)
                is LoadResult.Failed -> state.value = LibraryUiState.Failed(result.problems)
            }
        }
    }

    private suspend fun showWithEdits(bundled: Library) {
        editsRepository.edits
            .combine(instructorsRepository.edits) { edits, instructors ->
                bundled.withEdits(edits).withInstructors(instructors)
            }
            .onUnreadable { e ->
                val problem = SchoolProblem(R.string.problem_edits_unreadable, listOf(e.message.orEmpty()))
                state.value = LibraryUiState.Failed(listOf(problem))
            }
            .combine(favoritesRepository.favorites.orElse(emptySet())) { library, starred ->
                LibraryUiState.Ready(library, favorites = starred)
            }
            .combine(learnedRepository.learned.orElse(emptySet())) { ready, learned -> ready.copy(learned = learned) }
            .combine(journalRepository.notes.orElse(emptyMap())) { ready, notes -> ready.copy(notes = notes) }
            .combine(journalRepository.recent.orElse(emptyList())) { ready, recent -> ready.copy(recent = recent) }
            .combine(journalRepository.homeLocation.orElse(null)) { ready, home -> ready.copy(homeLocation = home) }
            .collect(::show)
    }

    /** Losing stars, checks or notes for a session is better than not opening the library. */
    private fun <T> Flow<T>.orElse(fallback: T): Flow<T> = onUnreadable { emit(fallback) }

    /** Handles a failure to read from storage; anything else is a bug, and is thrown on. */
    private fun <T> Flow<T>.onUnreadable(handle: suspend FlowCollector<T>.(IOException) -> Unit): Flow<T> =
        catch { e ->
            if (e !is IOException) throw e
            handle(e)
        }

    private fun show(latest: LibraryUiState.Ready) {
        state.update {
            // A failure to read the edits stays on screen.
            when (it) {
                is LibraryUiState.Ready -> latest.copy(filter = it.filter)
                LibraryUiState.Loading -> latest
                is LibraryUiState.Failed -> it
            }
        }
    }

    fun save(technique: Technique) {
        viewModelScope.launch { editsRepository.put(listOf(technique)) }
    }

    fun saveInstructor(instructor: Instructor) {
        viewModelScope.launch {
            instructorsRepository.put(listOf(instructor))
            instructorsRepository.deleteUnusedRecordings()
        }
    }

    fun newRecording(): Recording = instructorsRepository.newRecording()

    /** An introduction recorded here, else one bundled with the app; null if there's neither. */
    fun introUri(video: String, library: Library): String? = instructorsRepository.playbackUri(video)
        ?: video.takeIf { it in library.availableVideos }?.let(repository::videoUri)

    fun shareUri(video: String): String? = instructorsRepository.shareUri(video)

    fun setFavorite(video: String, favorite: Boolean) {
        viewModelScope.launch { favoritesRepository.setFavorite(video, favorite) }
    }

    fun setLearned(video: String, learned: Boolean) {
        viewModelScope.launch { learnedRepository.setLearned(video, learned) }
    }

    fun setNote(video: String, note: String) {
        viewModelScope.launch { journalRepository.setNote(video, note) }
    }

    fun addRecent(video: String) {
        viewModelScope.launch { journalRepository.addRecent(video) }
    }

    fun setHomeLocation(name: String?) {
        viewModelScope.launch { journalRepository.setHomeLocation(name) }
    }

    fun toggleFavoritesOnly() = updateFilter { it.copy(favoritesOnly = !it.favoritesOnly) }

    fun videoUri(video: String): String = repository.videoUri(video)

    fun search(query: String) = updateFilter { it.copy(query = query) }

    fun toggle(category: String, value: String) = updateFilter { it.toggle(category, value) }

    fun toggleInstructor(name: String) = updateFilter { it.toggleInstructor(name) }

    fun clearFilters() = updateFilter { TechniqueFilter() }

    private fun updateFilter(change: (TechniqueFilter) -> TechniqueFilter) {
        state.update { if (it is LibraryUiState.Ready) it.copy(filter = change(it.filter)) else it }
    }
}
