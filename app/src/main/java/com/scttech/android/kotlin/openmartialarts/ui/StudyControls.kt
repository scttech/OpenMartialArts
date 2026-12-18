package com.scttech.android.kotlin.openmartialarts.ui

import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.DEFAULT_FRAME_RATE
import com.scttech.android.kotlin.openmartialarts.model.stepFrames
import kotlin.time.Duration.Companion.milliseconds

/** For studying a movement: flip it to the other side, or go through it a frame at a time. */
@Composable
fun StudyControls(playback: PlaybackState, modifier: Modifier = Modifier) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = playback.mirrored,
            onClick = { playback.mirrored = !playback.mirrored },
            label = { Text(stringResource(R.string.mirror)) },
        )
        StepButton(R.drawable.ic_frame_back, R.string.previous_frame) { playback.player?.step(-1) }
        StepButton(R.drawable.ic_frame_forward, R.string.next_frame) { playback.player?.step(1) }
    }
}

@Composable
private fun StepButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(painterResource(icon), stringResource(label)) }
}

/** Pauses, then moves [frames] frames. */
private fun Player.step(frames: Int) {
    if (duration == C.TIME_UNSET) return
    pause()
    val target = stepFrames(currentPosition.milliseconds, duration.milliseconds, frameRate(), frames)
    seekTo(target.inWholeMilliseconds)
}

@OptIn(UnstableApi::class)
private fun Player.frameRate(): Float {
    val formats = currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
        .map { it.getTrackFormat(0) }
    return formats.map { it.frameRate }.firstOrNull { it != Format.NO_VALUE.toFloat() && it > 0f }
        ?: DEFAULT_FRAME_RATE
}
