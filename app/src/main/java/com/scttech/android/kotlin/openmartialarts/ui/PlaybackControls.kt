package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.PlaybackSettings
import java.text.NumberFormat

/** Keeps [player] and the saved settings in step, whichever side changes. */
@Composable
fun SyncPlaybackSettings(player: Player?, viewModel: PlaybackSettingsViewModel, settings: PlaybackSettings?) {
    DisposableEffect(player, settings) {
        if (player != null && settings != null) {
            player.repeatMode = if (settings.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            player.setPlaybackSpeed(settings.speed)
            player.volume = if (settings.muted) 0f else 1f
        }
        onDispose {}
    }

    // Changes made with the player's own buttons, which are the only controls in full screen.
    val model by rememberUpdatedState(viewModel)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRepeatModeChanged(repeatMode: Int) {
                model.setLoop(repeatMode != Player.REPEAT_MODE_OFF)
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                model.setSpeed(playbackParameters.speed)
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
}

@Composable
fun PlaybackControls(
    settings: PlaybackSettings,
    onLoopChange: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = settings.loop,
            onClick = { onLoopChange(!settings.loop) },
            label = { Text(stringResource(R.string.loop)) },
        )
        PlaybackSettings.SPEEDS.forEach { speed ->
            FilterChip(
                selected = settings.speed == speed,
                onClick = { onSpeedChange(speed) },
                label = { Text(stringResource(R.string.speed_value, NumberFormat.getInstance().format(speed))) },
            )
        }
    }
}
