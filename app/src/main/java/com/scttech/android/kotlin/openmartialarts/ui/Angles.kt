package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.CardImage
import com.scttech.android.kotlin.openmartialarts.data.CardImages
import com.scttech.android.kotlin.openmartialarts.model.Angle
import com.scttech.android.kotlin.openmartialarts.model.Technique

private const val THUMBNAIL_ASPECT = 16f / 9f
private val THUMBNAIL_WIDTH = 72.dp

/** A button per view of [technique]. Nothing for a technique with only its main video. */
@Composable
fun AngleChips(technique: Technique, shown: String, onShow: (String) -> Unit) {
    if (technique.otherAngles.isEmpty()) return
    FlowRow(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AngleChip(stringResource(R.string.main_angle), shown == technique.video) { onShow(technique.video) }
        technique.otherAngles.forEachIndexed { index, angle ->
            // The main video is the first angle.
            val label = angle.name.ifBlank { stringResource(R.string.angle_number, index + 2) }
            AngleChip(label, shown == angle.video) { onShow(angle.video) }
        }
    }
}

@Composable
private fun AngleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

/** What the editor needs to offer and picture other videos. */
class AngleSources(
    val choices: (Technique) -> List<Technique>,
    val images: CardImages,
)

/** Names and removes a technique's angles, and adds more. */
@Composable
fun AnglesEditor(draft: Technique, sources: AngleSources, onChange: (Technique) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val choices = sources.choices(draft)
    if (draft.otherAngles.isEmpty() && choices.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.angles), style = MaterialTheme.typography.titleSmall)
        draft.otherAngles.forEach { angle ->
            AngleRow(
                angle,
                sources.images,
                onRename = { name -> onChange(draft.renameAngle(angle.video, name)) },
                onRemove = { onChange(draft.copy(angles = draft.otherAngles - angle)) },
            )
        }
        if (choices.isNotEmpty()) {
            OutlinedButton(onClick = { picking = true }) { Text(stringResource(R.string.add_angle)) }
        }
    }
    if (picking) {
        AnglePicker(choices, sources.images, onDismiss = { picking = false }) { video ->
            onChange(draft.copy(angles = draft.otherAngles + Angle(video)))
            picking = false
        }
    }
}

private fun Technique.renameAngle(video: String, name: String): Technique =
    copy(angles = otherAngles.map { if (it.video == video) it.copy(name = name) else it })

@Composable
private fun AngleRow(angle: Angle, images: CardImages, onRename: (String) -> Unit, onRemove: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Thumbnail(angle.video, images)
        OutlinedTextField(
            value = angle.name,
            onValueChange = onRename,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.angle_name, angle.video)) },
            singleLine = true,
        )
        IconButton(onClick = onRemove) {
            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.remove_angle, angle.video))
        }
    }
}

@Composable
private fun AnglePicker(
    choices: List<Technique>,
    images: CardImages,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_angle)) },
        text = {
            LazyColumn {
                items(choices, key = { it.video }) { choice ->
                    ListItem(
                        onClick = { onPick(choice.video) },
                        leadingContent = { Thumbnail(choice.video, images) },
                        supportingContent = { Text(choice.video) },
                    ) {
                        Text(choice.title)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** A frame of the video, as file names alone rarely say which is which. */
@Composable
private fun Thumbnail(video: String, images: CardImages) {
    PackPicture(
        CardImage.VideoFrame(video),
        images,
        Modifier
            .width(THUMBNAIL_WIDTH)
            .aspectRatio(THUMBNAIL_ASPECT),
    )
}
