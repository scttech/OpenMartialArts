package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openmartialarts.R

private const val NOTE_LINES = 4

/** The person's own notes, kept apart from the school's description. */
@Composable
fun MyNotes(note: String, onSave: (String) -> Unit, modifier: Modifier = Modifier) {
    var editing by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        if (note.isNotEmpty()) {
            Text(stringResource(R.string.my_notes), style = MaterialTheme.typography.titleMedium)
            Text(note, style = MaterialTheme.typography.bodyLarge)
        }
        TextButton(onClick = { editing = true }) {
            Text(stringResource(if (note.isEmpty()) R.string.add_note else R.string.edit_note))
        }
    }
    if (editing) {
        NoteDialog(
            note,
            onSave = {
                onSave(it)
                editing = false
            },
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun NoteDialog(note: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.my_notes)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = NOTE_LINES,
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
