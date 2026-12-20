package com.scttech.android.kotlin.openmartialarts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openmartialarts.data.AttemptsRepository
import com.scttech.android.kotlin.openmartialarts.data.Recording
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The saved attempt at [technique]; [uri] is null when there's none. */
data class Attempt(val technique: String, val uri: String?, val failed: Boolean = false)

class CompareViewModel(private val attempts: AttemptsRepository) : ViewModel() {
    private val mutableAttempt = MutableStateFlow<Attempt?>(null)

    /** Null until the first one has been looked for. */
    val attempt: StateFlow<Attempt?> = mutableAttempt.asStateFlow()

    fun load(technique: String) = change(technique) {}

    fun newRecording(): Recording = attempts.newRecording()

    fun keep(technique: String, recording: String) = change(technique) { attempts.keep(technique, recording) }

    fun copy(technique: String, source: String) = change(technique) { attempts.copy(technique, source) }

    fun delete(technique: String) = change(technique) { attempts.delete(technique) }

    /** Applies [work], then shows what's saved, which after a failure is whatever was there before. */
    private fun change(technique: String, work: suspend () -> Unit) {
        viewModelScope.launch {
            val failed = try {
                work()
                false
            } catch (_: IOException) {
                true
            } catch (_: SecurityException) {
                true
            }
            mutableAttempt.value = Attempt(technique, attempts.find(technique), failed)
        }
    }
}
