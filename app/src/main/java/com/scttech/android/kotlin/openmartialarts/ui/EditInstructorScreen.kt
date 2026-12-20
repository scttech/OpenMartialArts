package com.scttech.android.kotlin.openmartialarts.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.Recording
import com.scttech.android.kotlin.openmartialarts.model.Instructor
import java.util.UUID
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.json.Json

private const val VIDEO_TYPE = "video/mp4"

/** Keeps introductions short. Not every camera app honors it. */
private val MAX_INTRO = 1.minutes

private val instructorSaver = Saver<Instructor, String>(
    save = { Json.encodeToString(Instructor.serializer(), it) },
    restore = { Json.decodeFromString(Instructor.serializer(), it) },
)

/** Where introductions are recorded to, played from and shared from. */
class IntroVideos(
    val newRecording: () -> Recording,
    val playbackUri: (String) -> String?,
    val shareUri: (String) -> String?,
)

class EditInstructorActions(
    val onSave: (Instructor) -> Unit,
    val onClose: () -> Unit,
    val onDeleted: () -> Unit,
)

/** A null [original] is someone new. */
@Composable
fun EditInstructorScreen(original: Instructor?, videos: IntroVideos, actions: EditInstructorActions) {
    val initial = rememberSaveable(saver = instructorSaver) {
        original ?: Instructor(name = "", id = UUID.randomUUID().toString())
    }
    var draft by rememberSaveable(stateSaver = instructorSaver) { mutableStateOf(initial) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val close = { if (draft == initial) actions.onClose() else confirmDiscard = true }
    BackHandler(onBack = close)

    Scaffold(
        topBar = {
            InstructorTopBar(isNew = original == null, canSave = draft.name.isNotBlank(), onClose = close) {
                // The key stays what it was, so a new name isn't a new person.
                actions.onSave(draft.copy(name = draft.name.trim(), id = initial.id.ifEmpty { initial.name }))
                actions.onClose()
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
            ProfileFields(draft) { draft = it }
            IntroEditor(draft.video, videos) { draft = draft.copy(video = it) }
            original?.let {
                DeleteInstructor(it.name) {
                    actions.onSave(it.copy(id = it.key, video = "", removed = true))
                    actions.onDeleted()
                }
            }
        }
    }
    if (confirmDiscard) {
        ConfirmDialog(
            message = R.string.discard_changes,
            confirm = R.string.discard,
            dismiss = R.string.keep_editing,
            onConfirm = actions.onClose,
            onDismiss = { confirmDiscard = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstructorTopBar(isNew: Boolean, canSave: Boolean, onClose: () -> Unit, onSave: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(if (isNew) R.string.add_instructor else R.string.edit_instructor)) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
            }
        },
        actions = { TextButton(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.save)) } },
    )
}

@Composable
private fun ProfileFields(draft: Instructor, onChange: (Instructor) -> Unit) {
    OutlinedTextField(
        value = draft.name,
        onValueChange = { onChange(draft.copy(name = it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.name)) },
        singleLine = true,
    )
    OutlinedTextField(
        value = draft.rank,
        onValueChange = { onChange(draft.copy(rank = it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.rank)) },
        singleLine = true,
    )
    OutlinedTextField(
        value = draft.bio,
        onValueChange = { onChange(draft.copy(bio = it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.about)) },
        minLines = 4,
    )
}

/** Records, previews, shares and removes the optional introduction. */
@Composable
private fun IntroEditor(video: String, videos: IntroVideos, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.intro_video), style = MaterialTheme.typography.titleSmall)
        videos.playbackUri(video)?.let { IntroPlayer(it) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecordButton(hasVideo = video.isNotEmpty(), videos.newRecording, onChange)
            videos.shareUri(video)?.let { ShareButton(it) }
            if (video.isNotEmpty()) {
                TextButton(onClick = { onChange("") }) { Text(stringResource(R.string.remove_video)) }
            }
        }
    }
}

@Composable
private fun RecordButton(hasVideo: Boolean, newRecording: () -> Recording, onRecorded: (String) -> Unit) {
    var pending by rememberSaveable { mutableStateOf("") }
    val camera = rememberLauncherForActivityResult(remember { CaptureLimitedVideo(MAX_INTRO) }) { saved ->
        if (saved) onRecorded(pending)
    }
    val context = LocalContext.current
    val noCamera = stringResource(R.string.no_camera)
    OutlinedButton(
        onClick = {
            val recording = newRecording()
            pending = recording.name
            try {
                camera.launch(recording.uri.toUri())
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noCamera, Toast.LENGTH_SHORT).show()
            }
        },
    ) {
        Text(stringResource(if (hasVideo) R.string.record_again else R.string.record_video))
    }
}

/** A recording is only on this device until it's sent somewhere. */
@Composable
private fun ShareButton(uri: String) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val send = Intent(Intent.ACTION_SEND)
                .setType(VIDEO_TYPE)
                .putExtra(Intent.EXTRA_STREAM, uri.toUri())
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, null))
        },
    ) {
        Text(stringResource(R.string.share_video))
    }
}

@Composable
private fun DeleteInstructor(name: String, onDelete: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { confirming = true }) { Text(stringResource(R.string.delete_instructor)) }
    if (confirming) {
        ConfirmDialog(
            message = R.string.delete_instructor_warning,
            confirm = R.string.delete_instructor,
            dismiss = R.string.cancel,
            onConfirm = onDelete,
            onDismiss = { confirming = false },
            argument = name,
        )
    }
}

@Composable
fun ConfirmDialog(
    @StringRes message: Int,
    @StringRes confirm: Int,
    @StringRes dismiss: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    argument: String = "",
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(stringResource(message, argument)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(dismiss)) } },
    )
}
