package com.scttech.android.kotlin.openmartialarts.ui

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.PlaybackSettings
import com.scttech.android.kotlin.openmartialarts.model.Technique
import java.text.NumberFormat
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.DurationUnit

private val MAX_ATTEMPT = 2.minutes

/** One of the two videos, and the point in it where the movement starts. */
private class Side(val playback: PlaybackState, val mark: Long, val onMark: (Long) -> Unit)

/** The ways to get a video of your own. */
private class AttemptSources(val record: () -> Unit, val choose: () -> Unit)

/** The school's video beside your own, to be lined up and played together. */
@Composable
fun CompareScreen(technique: Technique, referenceUri: String, viewModel: CompareViewModel, onBack: () -> Unit) {
    LaunchedEffect(technique.video) { viewModel.load(technique.video) }
    val latest by viewModel.attempt.collectAsStateWithLifecycle()
    val attempt = latest?.takeIf { it.technique == technique.video }
    val sources = rememberAttemptSources(technique.video, viewModel)

    Scaffold(topBar = { BackTopBar(technique.title, onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (attempt?.failed == true) {
                Text(
                    stringResource(R.string.attempt_failed),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            val reference = rememberSide(referenceUri)
            val own = attempt?.uri?.let { rememberSide(it) }
            Panes(
                first = { SidePane(R.string.instructor, reference, it) },
                second = {
                    if (own == null) {
                        NoAttempt(sources, it)
                    } else {
                        OwnPane(own, sources, { viewModel.delete(technique.video) }, it)
                    }
                },
                modifier = Modifier.weight(1f),
            )
            own?.let { TogetherControls(reference, it) }
        }
    }
}

@Composable
private fun rememberSide(uri: String): Side {
    val playback = rememberPlayback(uri)
    var mark by rememberSaveable(uri) { mutableLongStateOf(0L) }
    return Side(playback, mark) { mark = it }
}

/** Stacked on a tall screen, side by side on a wide one. */
@Composable
private fun Panes(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SidePane(
    @StringRes label: Int,
    side: Side,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Column(modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            VideoPlayer(
                side.playback,
                fullScreen = false,
                onFullScreenChange = null,
                modifier = Modifier.aspectRatio(side.playback.aspectRatio),
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudyControls(side.playback)
            StartMark(side)
            actions()
        }
    }
}

@Composable
private fun StartMark(side: Side) {
    val seconds = side.mark.milliseconds.toDouble(DurationUnit.SECONDS)
    FilterChip(
        selected = side.mark > 0,
        onClick = { side.playback.player?.let { side.onMark(it.currentPosition) } },
        label = { Text(stringResource(R.string.start_here, seconds)) },
    )
}

@Composable
private fun OwnPane(side: Side, sources: AttemptSources, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    // Two soundtracks at once are only noise.
    val player = side.playback.player
    DisposableEffect(player) {
        player?.volume = 0f
        onDispose {}
    }
    SidePane(R.string.your_video, side, modifier) {
        TextButton(onClick = sources.record) { Text(stringResource(R.string.record_again)) }
        TextButton(onClick = sources.choose) { Text(stringResource(R.string.choose_video)) }
        RemoveAttempt(onDelete)
    }
}

/** Asks first, as there's no getting it back. */
@Composable
private fun RemoveAttempt(onRemove: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { confirming = true }) { Text(stringResource(R.string.remove_video)) }
    if (confirming) {
        ConfirmDialog(
            message = R.string.remove_attempt_warning,
            confirm = R.string.remove_video,
            dismiss = R.string.cancel,
            onConfirm = {
                confirming = false
                onRemove()
            },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
private fun NoAttempt(sources: AttemptSources, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.compare_hint))
        Button(onClick = sources.record) { Text(stringResource(R.string.record_video)) }
        OutlinedButton(onClick = sources.choose) { Text(stringResource(R.string.choose_video)) }
    }
}

@Composable
private fun rememberAttemptSources(technique: String, viewModel: CompareViewModel): AttemptSources {
    var pending by rememberSaveable { mutableStateOf("") }
    val camera = rememberLauncherForActivityResult(remember { CaptureLimitedVideo(MAX_ATTEMPT) }) { saved ->
        if (saved) viewModel.keep(technique, pending)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.copy(technique, uri.toString())
    }
    val context = LocalContext.current
    val noCamera = stringResource(R.string.no_camera)
    return AttemptSources(
        record = {
            val recording = viewModel.newRecording()
            pending = recording.name
            try {
                camera.launch(recording.uri.toUri())
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noCamera, Toast.LENGTH_SHORT).show()
            }
        },
        choose = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
    )
}

private fun Side.restart() {
    playback.player?.run {
        seekTo(mark)
        play()
    }
}

/** Plays, pauses, slows and loops both videos as one. */
@Composable
private fun TogetherControls(reference: Side, own: Side) {
    var speed by rememberSaveable { mutableFloatStateOf(1f) }
    var loop by rememberSaveable { mutableStateOf(false) }
    val both = listOf(reference, own)
    val restart = { both.forEach { it.restart() } }
    both.forEach { side ->
        val player = side.playback.player
        DisposableEffect(player, speed) {
            player?.setPlaybackSpeed(speed)
            onDispose {}
        }
        // Whichever ends first sends both back to their marks.
        OnEnded(player) { if (loop) restart() }
    }
    FlowRow(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = restart) { Text(stringResource(R.string.play_both)) }
        OutlinedButton(onClick = { both.forEach { it.playback.player?.pause() } }) {
            Text(stringResource(R.string.pause_both))
        }
        FilterChip(selected = loop, onClick = { loop = !loop }, label = { Text(stringResource(R.string.loop)) })
        PlaybackSettings.SPEEDS.forEach { value ->
            FilterChip(
                selected = speed == value,
                onClick = { speed = value },
                label = { Text(stringResource(R.string.speed_value, NumberFormat.getInstance().format(value))) },
            )
        }
    }
}

@Composable
private fun OnEnded(player: Player?, action: () -> Unit) {
    val latest by rememberUpdatedState(action)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) latest()
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
}
