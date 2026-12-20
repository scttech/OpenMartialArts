package com.scttech.android.kotlin.openmartialarts.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.RepeatModeUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Section
import kotlin.time.Duration.Companion.milliseconds

private const val DEFAULT_ASPECT = 16f / 9f
private const val NO_SECTION = -1L

/** Playback that outlives any one view of it, so switching to full screen doesn't restart the video. */
@Stable
class PlaybackState(var position: Long = 0L, var playing: Boolean = false, aspect: Float = DEFAULT_ASPECT) {
    var player by mutableStateOf<Player?>(null)

    /** Null plays the whole video. */
    var section by mutableStateOf<Section?>(null)

    /** Flipped left to right, to see a technique from the other side. */
    var mirrored by mutableStateOf(false)

    /** Width divided by height of the video as it's displayed. */
    var aspectRatio by mutableFloatStateOf(aspect)

    companion object {
        val Saver: Saver<PlaybackState, Any> = listSaver(
            save = {
                val section = it.section
                listOf(
                    it.position,
                    it.playing,
                    it.aspectRatio,
                    section?.start?.inWholeMilliseconds ?: NO_SECTION,
                    section?.end?.inWholeMilliseconds ?: NO_SECTION,
                    it.mirrored,
                )
            },
            restore = {
                PlaybackState(it[0] as Long, it[1] as Boolean, it[2] as Float).apply {
                    val start = it[3] as Long
                    mirrored = it[5] as Boolean
                    if (start != NO_SECTION) section = Section(start.milliseconds, (it[4] as Long).milliseconds)
                }
            },
        )
    }
}

private class AspectListener(private val state: PlaybackState) : Player.Listener {
    override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (videoSize.width > 0 && videoSize.height > 0) {
            state.aspectRatio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
        }
    }
}

/** Where a video should begin. */
class Place(val position: Long = 0L, val playing: Boolean = false)

/** Where [this] has got to, or the beginning if there's no player yet. */
fun PlaybackState.place(): Place = player?.let { Place(it.currentPosition, it.playWhenReady) } ?: Place()

/** A player for [uri] that keeps its place across rotation and backgrounding. */
@Composable
fun rememberPlayback(uri: String, start: Place = Place()): PlaybackState {
    val context = LocalContext.current
    val state = rememberSaveable(uri, saver = PlaybackState.Saver) { PlaybackState(start.position, start.playing) }

    LifecycleStartEffect(uri) {
        val player = ExoPlayer.Builder(context).build().apply {
            addListener(AspectListener(state))
            setMediaItem(MediaItem.fromUri(uri), state.position)
            playWhenReady = state.playing
            prepare()
        }
        state.player = player
        onStopOrDispose {
            state.position = player.currentPosition
            state.playing = player.playWhenReady
            state.player = null
            player.release()
        }
    }
    return state
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    state: PlaybackState,
    fullScreen: Boolean,
    /** Null leaves out the full screen button. */
    onFullScreenChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            // A layout, as only XML can ask for the kind of surface that can be flipped.
            (LayoutInflater.from(context).inflate(R.layout.player_view, FrameLayout(context), false) as PlayerView).apply {
                setBackgroundColor(Color.BLACK)
                setShowPreviousButton(false)
                setShowNextButton(false)
                setRepeatToggleModes(RepeatModeUtil.REPEAT_TOGGLE_MODE_ONE)
                setFullscreenButtonState(fullScreen)
                setFullscreenButtonClickListener(onFullScreenChange?.let { PlayerView.FullscreenButtonClickListener(it) })
            }
        },
        modifier = modifier,
        update = {
            it.player = state.player
            it.videoSurfaceView?.scaleX = if (state.mirrored) -1f else 1f
        },
        onRelease = { it.player = null },
    )
}
