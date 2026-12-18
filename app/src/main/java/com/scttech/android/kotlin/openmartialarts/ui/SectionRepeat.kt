package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberRangeSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.C
import androidx.media3.common.Player
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import com.scttech.android.kotlin.openmartialarts.model.Section
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlinx.coroutines.delay

private val CHECK_INTERVAL = 30.milliseconds

/** Sends [player] back to the start of [section] each time it plays past the end. */
@Composable
fun RepeatSection(player: Player?, section: Section?) {
    LaunchedEffect(player, section) {
        while (player != null && section != null) {
            if (player.playWhenReady && player.playbackState != Player.STATE_BUFFERING) {
                section.restartFrom(player.currentPosition.milliseconds)
                    ?.let { player.seekTo(it.inWholeMilliseconds) }
            }
            delay(CHECK_INTERVAL)
        }
    }
}

/** One video's saved section, and where to save changes to it. */
class SectionMemory(val saved: SavedSection?, val save: (SavedSection) -> Unit)

/** A switch for repeating part of the video, with a slider to choose which part. */
@Composable
fun SectionControls(playback: PlaybackState, memory: SectionMemory, modifier: Modifier = Modifier) {
    val length = videoLength(playback.player) ?: return
    if (length <= Section.MIN_LENGTH) return
    LaunchedEffect(playback, memory.saved, length) { playback.section = memory.saved?.activeIn(length) }
    val section = playback.section
    Column(modifier) {
        FilterChip(
            selected = section != null,
            onClick = {
                val kept = memory.saved?.section?.takeIf { it.end <= length } ?: Section(Duration.ZERO, length)
                playback.section = if (section == null) kept else null
                memory.save(SavedSection(section ?: kept, enabled = section == null))
            },
            label = { Text(stringResource(R.string.repeat_section)) },
        )
        if (section != null) {
            SectionSlider(playback, section, length, memory.save)
        }
    }
}

/** Null until the player knows how long the video is. */
@Composable
private fun videoLength(player: Player?): Duration? {
    var length by remember(player) { mutableStateOf(player?.length()) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                length = player?.length() ?: length
            }
        }
        player?.addListener(listener)
        length = player?.length() ?: length
        onDispose { player?.removeListener(listener) }
    }
    return length
}

private fun Player.length(): Duration? = duration.takeIf { it != C.TIME_UNSET }?.milliseconds

/** The video is held still on whichever end is being dragged, so it can be placed by eye. */
@Composable
private fun SectionSlider(
    playback: PlaybackState,
    section: Section,
    length: Duration,
    onChosen: (SavedSection) -> Unit,
) {
    var resume by remember { mutableStateOf<Boolean?>(null) }
    val slider = rememberRangeSliderState(
        startValue = section.start.inMillis(),
        endValue = section.end.inMillis(),
        trackRange = 0f..length.inMillis(),
    )
    RangeSlider(
        state = slider,
        onValueChange = { range ->
            val changed = Section(range.start.toLong().milliseconds, range.endInclusive.toLong().milliseconds)
            val player = playback.player
            if (player != null && changed.end - changed.start >= Section.MIN_LENGTH) {
                if (resume == null) resume = player.playWhenReady
                player.playWhenReady = false
                val moved = if (changed.start != section.start) changed.start else changed.end
                player.seekTo(moved.inWholeMilliseconds)
                playback.section = changed
                slider.startValue = range.start
                slider.endValue = range.endInclusive
            }
        },
        onValueChangeFinished = {
            playback.player?.let { player ->
                playback.section?.let { player.seekTo(it.start.inWholeMilliseconds) }
                resume?.let { player.playWhenReady = it }
            }
            playback.section?.let { onChosen(SavedSection(it, enabled = true)) }
            resume = null
        },
    )
    Text(
        stringResource(
            R.string.section_range,
            section.start.toDouble(DurationUnit.SECONDS),
            section.end.toDouble(DurationUnit.SECONDS),
        ),
        style = MaterialTheme.typography.bodySmall,
    )
}

private fun Duration.inMillis(): Float = inWholeMilliseconds.toFloat()
