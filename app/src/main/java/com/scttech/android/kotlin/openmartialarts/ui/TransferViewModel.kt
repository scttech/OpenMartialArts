package com.scttech.android.kotlin.openmartialarts.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.EditsRepository
import com.scttech.android.kotlin.openmartialarts.data.InstructorsRepository
import com.scttech.android.kotlin.openmartialarts.data.FavoritesRepository
import com.scttech.android.kotlin.openmartialarts.data.JournalRepository
import com.scttech.android.kotlin.openmartialarts.data.LearnedRepository
import com.scttech.android.kotlin.openmartialarts.data.Library
import com.scttech.android.kotlin.openmartialarts.data.ParseResult
import com.scttech.android.kotlin.openmartialarts.data.PersonalData
import com.scttech.android.kotlin.openmartialarts.data.PlaybackSettingsRepository
import com.scttech.android.kotlin.openmartialarts.data.SchoolProblem
import com.scttech.android.kotlin.openmartialarts.data.TextDocuments
import com.scttech.android.kotlin.openmartialarts.data.exportSchool
import com.scttech.android.kotlin.openmartialarts.data.parseImport
import com.scttech.android.kotlin.openmartialarts.data.personalData
import com.scttech.android.kotlin.openmartialarts.model.Instructor
import com.scttech.android.kotlin.openmartialarts.model.Technique
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface TransferState {
    data object Idle : TransferState
    data class ConfirmImport(
        val techniques: List<Technique>,
        val personal: PersonalData = PersonalData(),
        val instructors: List<Instructor> = emptyList(),
    ) : TransferState
    data class Rejected(val problems: List<SchoolProblem>) : TransferState
    data class Message(@param:StringRes val messageId: Int) : TransferState
}

/** Exporting technique details, favorites, repeat sections, progress and notes to a file and bringing them back. */
class TransferViewModel(
    private val documents: TextDocuments,
    private val edits: EditsRepository,
    private val favorites: FavoritesRepository,
    private val playback: PlaybackSettingsRepository,
    private val learned: LearnedRepository,
    private val journal: JournalRepository,
    private val instructors: InstructorsRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow<TransferState>(TransferState.Idle)
    val state: StateFlow<TransferState> = mutableState.asStateFlow()

    fun export(uri: String, library: Library) = run(R.string.export_failed) {
        val personal = PersonalData(
            favorites.favorites.first(),
            playback.sections.first(),
            learned.learned.first(),
            journal.notes.first(),
        )
        documents.write(uri, exportSchool(library, personal))
        TransferState.Message(R.string.export_done)
    }

    /** Checks the file; nothing changes until [confirmImport]. */
    fun read(uri: String, library: Library) = run(R.string.import_failed) {
        when (val result = parseImport(documents.read(uri), library)) {
            is ParseResult.Valid ->
                TransferState.ConfirmImport(result.school.techniques, result.school.personalData, result.school.instructors)
            is ParseResult.Invalid -> TransferState.Rejected(result.problems)
        }
    }

    fun confirmImport() {
        val pending = mutableState.value as? TransferState.ConfirmImport ?: return
        dismiss()
        run(R.string.import_failed) {
            edits.put(pending.techniques)
            restore(pending.personal)
            restoreInstructors(pending.instructors)
            TransferState.Message(R.string.import_done)
        }
    }

    /** Adds to what's saved, so a file without favorites, sections, progress or notes doesn't clear any. */
    private suspend fun restore(personal: PersonalData) {
        personal.favorites.forEach { favorites.setFavorite(it, true) }
        personal.learned.forEach { learned.setLearned(it, true) }
        personal.notes.forEach { (video, note) -> journal.setNote(video, note) }
        personal.sections.forEach { (video, section) -> playback.setSection(video, section) }
    }

    /** A profile without a video doesn't take away one recorded here. */
    private suspend fun restoreInstructors(imported: List<Instructor>) {
        if (imported.isEmpty()) return
        val current = instructors.edits.first().associateBy { it.key }
        instructors.put(imported.map { it.copy(video = it.video.ifEmpty { current[it.key]?.video.orEmpty() }) })
    }

    fun dismiss() {
        mutableState.value = TransferState.Idle
    }

    private fun run(@StringRes failure: Int, work: suspend () -> TransferState) {
        viewModelScope.launch {
            mutableState.value = try {
                work()
            } catch (_: IOException) {
                TransferState.Message(failure)
            } catch (_: SecurityException) {
                TransferState.Message(failure)
            }
        }
    }
}
