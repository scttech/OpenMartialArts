package com.scttech.android.kotlin.openmartialarts.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.anglesSynced

/** Shown until a video exists, and the most of the window's height an inline video may take. */
private const val PLACEHOLDER_ASPECT = 16f / 9f
private const val MAX_INLINE_HEIGHT = 0.75f

class TechniqueActions(
    val note: String,
    val onSaveNote: (String) -> Unit,
    val related: RelatedTechniques,
    val isFavorite: Boolean,
    val onToggleFavorite: () -> Unit,
    val onBack: () -> Unit,
    val onEdit: () -> Unit,
    /** Given the video of the angle being watched. */
    val onCompare: (String) -> Unit,
)

@Composable
fun TechniqueScreen(
    technique: Technique,
    school: School,
    videoUri: (String) -> String?,
    playbackSettings: PlaybackSettingsViewModel,
    actions: TechniqueActions,
) {
    var chosen by rememberSaveable(technique.video) { mutableStateOf(technique.video) }
    // The chosen angle may have been removed since.
    val video = chosen.takeIf { it in technique.videos } ?: technique.video
    var start by remember { mutableStateOf(Place()) }
    val categories = school.categories
    val synced = school.anglesSynced(technique)
    // Angles filmed at once share a timeline, so they keep the place and the repeat section.
    val sectionVideo = if (synced) technique.video else video
    val shown = ShownVideo(video, videoUri(video), sectionVideo, start) { playback ->
        AngleChips(technique, video) { next ->
            start = if (synced && playback != null) playback.place() else Place()
            chosen = next
        }
    }
    if (shown.uri == null) {
        TechniqueDetails(technique, categories, actions) {
            MissingVideo(shown.video)
            shown.angleChips(null)
        }
    } else {
        VideoTechnique(technique, categories, shown, shown.uri, playbackSettings, actions)
    }
}

/** The angle being watched, and the chips for switching to another. */
private class ShownVideo(
    val video: String,
    val uri: String?,
    /** The video whose repeat section applies. */
    val sectionVideo: String,
    val start: Place,
    val angleChips: @Composable (PlaybackState?) -> Unit,
)

@Composable
private fun VideoTechnique(
    technique: Technique,
    categories: List<Category>,
    shown: ShownVideo,
    uri: String,
    playbackSettings: PlaybackSettingsViewModel,
    actions: TechniqueActions,
) {
    val playback = rememberPlayback(uri, shown.start)
    val settings by playbackSettings.settings.collectAsStateWithLifecycle()
    val sections by playbackSettings.sections.collectAsStateWithLifecycle()
    SyncPlaybackSettings(playback.player, playbackSettings, settings)
    RepeatSection(playback.player, playback.section)
    var fullScreen by rememberSaveable { mutableStateOf(false) }

    if (fullScreen) {
        BackHandler { fullScreen = false }
        FullScreenEffect(landscape = playback.aspectRatio > 1f)
        VideoPlayer(
            playback,
            fullScreen = true,
            onFullScreenChange = { fullScreen = it },
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        )
    } else {
        TechniqueDetails(technique, categories, actions) {
            InlineVideo(playback) { fullScreen = it }
            shown.angleChips(playback)
            StudyControls(playback, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
            settings?.let {
                PlaybackControls(
                    settings = it,
                    onLoopChange = playbackSettings::setLoop,
                    onSpeedChange = playbackSettings::setSpeed,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )
            }
            sections?.let {
                val memory = SectionMemory(it[shown.sectionVideo]) { section ->
                    playbackSettings.setSection(shown.sectionVideo, section)
                }
                SectionControls(playback, memory, Modifier.padding(horizontal = 16.dp))
            }
            OutlinedButton(
                onClick = { actions.onCompare(shown.video) },
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(stringResource(R.string.compare))
            }
        }
    }
}

/** As wide as the screen, unless that would make a tall video take over; then it's narrowed to fit. */
@Composable
private fun InlineVideo(playback: PlaybackState, onFullScreenChange: (Boolean) -> Unit) {
    val windowHeight = LocalWindowInfo.current.containerDpSize.height
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        VideoPlayer(
            playback,
            fullScreen = false,
            onFullScreenChange = onFullScreenChange,
            modifier = Modifier
                .heightIn(max = windowHeight * MAX_INLINE_HEIGHT)
                .aspectRatio(playback.aspectRatio),
        )
    }
}

@Composable
private fun MissingVideo(fileName: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(PLACEHOLDER_ASPECT)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.video_missing, fileName))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TechniqueDetails(
    technique: Technique,
    categories: List<Category>,
    actions: TechniqueActions,
    video: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = schoolTopBarColors(),
                title = { Text(technique.title) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                    }
                },
                actions = {
                    FavoriteButton(actions.isFavorite, actions.onToggleFavorite)
                    IconButton(onClick = actions.onEdit) {
                        Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_technique))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            video()
            TagList(technique, categories, Modifier.padding(16.dp))
            TechniqueInfo(technique, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
            Text(
                technique.description,
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            RelatedSection(actions.related)
            MyNotes(actions.note, actions.onSaveNote, Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        }
    }
}

@Composable
private fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        if (isFavorite) {
            Icon(
                painterResource(R.drawable.ic_star),
                stringResource(R.string.remove_favorite),
                tint = barAccentColor(),
            )
        } else {
            Icon(painterResource(R.drawable.ic_star_outline), stringResource(R.string.add_favorite))
        }
    }
}
