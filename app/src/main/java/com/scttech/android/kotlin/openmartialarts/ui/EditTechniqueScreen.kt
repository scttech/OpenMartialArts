package com.scttech.android.kotlin.openmartialarts.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.Technique
import kotlinx.serialization.json.Json

private val techniqueSaver = Saver<Technique, String>(
    save = { Json.encodeToString(Technique.serializer(), it) },
    restore = { Json.decodeFromString(Technique.serializer(), it) },
)

private const val MAX_VIDEO_HEIGHT = 0.4f

/** [onNext] returns null when there is no other uncategorized technique to move on to. */
class EditActions(
    val onSave: (Technique) -> Unit,
    val onClose: () -> Unit,
    val onNext: (Technique) -> (() -> Unit)?,
)

@Composable
fun EditTechniqueScreen(
    original: Technique,
    categories: List<Category>,
    videoUri: String?,
    angles: AngleSources,
    actions: EditActions,
) {
    var draft by rememberSaveable(stateSaver = techniqueSaver) { mutableStateOf(original) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val close = { if (draft == original) actions.onClose() else confirmDiscard = true }
    val save = { actions.onSave(draft.copy(title = draft.title.trim())) }
    BackHandler(onBack = close)

    Scaffold(
        topBar = {
            EditTopBar(canSave = draft.title.isNotBlank(), onClose = close) {
                save()
                actions.onClose()
            }
        },
        bottomBar = {
            actions.onNext(draft)?.let { next ->
                SaveAndNextButton(enabled = draft.title.isNotBlank()) {
                    save()
                    next()
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            videoUri?.let { EditVideo(it) }
            TextFields(draft) { draft = it }
            AnglesEditor(draft, angles) { draft = it }
            categories.forEach { category ->
                TagPicker(category, draft.tags[category.name].orEmpty()) { value ->
                    draft = draft.toggleTag(category, value)
                }
            }
            Text(
                stringResource(R.string.video_file, draft.video),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (confirmDiscard) {
        DiscardDialog(onDiscard = actions.onClose, onKeep = { confirmDiscard = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTopBar(canSave: Boolean, onClose: () -> Unit, onSave: () -> Unit) {
    TopAppBar(
        colors = schoolTopBarColors(),
        title = { Text(stringResource(R.string.edit_technique)) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
            }
        },
        actions = { SaveAction(canSave, onSave) },
    )
}

/** So the move can be watched while it's being described. */
@Composable
private fun EditVideo(uri: String) {
    val playback = rememberPlayback(uri)
    val windowHeight = LocalWindowInfo.current.containerDpSize.height
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        VideoPlayer(
            playback,
            fullScreen = false,
            onFullScreenChange = null,
            modifier = Modifier
                .heightIn(max = windowHeight * MAX_VIDEO_HEIGHT)
                .aspectRatio(playback.aspectRatio),
        )
    }
}

@Composable
private fun SaveAndNextButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(stringResource(R.string.save_and_next))
    }
}

@Composable
private fun TagPicker(category: Category, selected: List<String>, onToggle: (String) -> Unit) {
    Column {
        Text(category.name, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            category.values.forEach { value ->
                FilterChip(
                    selected = value in selected,
                    onClick = { onToggle(value) },
                    label = { Text(value) },
                    leadingIcon = category.colors[value]?.let { { ColorDot(it) } },
                )
            }
        }
    }
}

@Composable
private fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        text = { Text(stringResource(R.string.discard_changes)) },
        confirmButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.discard)) } },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.keep_editing)) } },
    )
}

private const val DISABLED_ALPHA = 0.38f

@Composable
fun SaveAction(enabled: Boolean, onClick: () -> Unit) {
    val color = barAccentColor()
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = color,
            disabledContentColor = color.copy(alpha = DISABLED_ALPHA),
        ),
    ) {
        Text(stringResource(R.string.save))
    }
}
