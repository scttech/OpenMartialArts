package com.scttech.android.kotlin.openmartialarts.model

/** How videos play. Applies to every technique until changed. */
data class PlaybackSettings(
    val loop: Boolean = false,
    val speed: Float = NORMAL_SPEED,
) {
    /** Slowed-down audio is too distorted to be useful, so it's silenced. */
    val muted: Boolean get() = speed < NORMAL_SPEED

    companion object {
        const val NORMAL_SPEED = 1f

        /** The speeds offered under a video, slowest first. */
        val SPEEDS = listOf(0.25f, 0.5f, 0.75f, NORMAL_SPEED)
    }
}
