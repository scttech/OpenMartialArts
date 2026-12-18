package com.scttech.android.kotlin.openmartialarts.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Part of a video that's played over and over. */
data class Section(val start: Duration, val end: Duration) {
    /** Where to jump to when playback at [position] has left the section, or null if it hasn't. */
    fun restartFrom(position: Duration): Duration? =
        start.takeIf { position >= end || position < start - SEEK_TOLERANCE }

    companion object {
        val MIN_LENGTH = 500.milliseconds

        /** Seeking can land slightly early, which mustn't trigger another seek. */
        private val SEEK_TOLERANCE = 250.milliseconds
    }
}

/** The section last chosen for a video. It's kept while switched off, so it can be brought back. */
data class SavedSection(val section: Section, val enabled: Boolean) {
    /** Null if there's nothing to repeat, including when the video has since become shorter. */
    fun activeIn(length: Duration): Section? = section.takeIf { enabled && it.end <= length }

    fun encode(): String = "${section.start.inWholeMilliseconds},${section.end.inWholeMilliseconds},$enabled"

    companion object {
        /** Null if [text] isn't something [encode] wrote. */
        fun decode(text: String): SavedSection? {
            val parts = text.split(',')
            val start = parts.getOrNull(0)?.toLongOrNull()
            val end = parts.getOrNull(1)?.toLongOrNull()
            if (start == null || end == null) return null
            return SavedSection(Section(start.milliseconds, end.milliseconds), parts.getOrNull(2).toBoolean())
        }
    }
}
