package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.annotation.StringRes
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Technique
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.days

@Composable
fun TextFields(draft: Technique, onChange: (Technique) -> Unit) {
    Field(R.string.name, draft.title, isError = draft.title.isBlank()) { onChange(draft.copy(title = it)) }
    OutlinedTextField(
        value = draft.description,
        onValueChange = { onChange(draft.copy(description = it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.notes)) },
        minLines = 3,
    )
    DateField(draft.date) { onChange(draft.copy(date = it)) }
    Field(R.string.instructor, draft.instructor) { onChange(draft.copy(instructor = it)) }
    Field(R.string.partner, draft.partner) { onChange(draft.copy(partner = it)) }
    KeywordsField(draft.keywords) { onChange(draft.copy(keywords = it)) }
}

@Composable
private fun Field(@StringRes label: Int, value: String, isError: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        isError = isError,
        singleLine = true,
    )
}

/** Keeps what's typed separately, so a trailing comma or space isn't swallowed mid-word. */
@Composable
private fun KeywordsField(keywords: List<String>, onChange: (List<String>) -> Unit) {
    var text by rememberSaveable { mutableStateOf(keywords.joinToString(", ")) }
    Field(R.string.keywords, text) { typed ->
        text = typed
        onChange(typed.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct())
    }
}

@Composable
private fun DateField(date: String, onChange: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { picking = true }) {
            Text(
                if (date.isEmpty()) {
                    stringResource(R.string.set_date)
                } else {
                    stringResource(R.string.date_line, formatDate(date))
                },
            )
        }
        if (date.isNotEmpty()) {
            TextButton(onClick = { onChange("") }) { Text(stringResource(R.string.clear_filters)) }
        }
    }
    if (picking) {
        DatePopup(date, onPick = onChange, onDismiss = { picking = false })
    }
}

/** The date picker works in milliseconds at midnight UTC. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePopup(date: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val initial = date.takeIf { it.isNotEmpty() }
        ?.let { LocalDate.parse(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }
    val picker = rememberDatePickerState(initialSelectedDateMillis = initial)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    picker.selectedDateMillis?.let {
                        onPick(LocalDate.ofEpochDay(it / 1.days.inWholeMilliseconds).toString())
                    }
                    onDismiss()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        DatePicker(picker)
    }
}
