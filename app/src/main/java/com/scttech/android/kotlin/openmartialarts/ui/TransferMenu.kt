package com.scttech.android.kotlin.openmartialarts.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.Library

private const val EXPORT_NAME = "techniques.json"
private const val JSON_TYPE = "application/json"

/** Some file providers don't label .json files as JSON. */
private val importTypes = arrayOf(JSON_TYPE, "application/octet-stream", "text/plain")

@Composable
fun TransferMenu(transfer: TransferViewModel, library: Library, onAbout: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(JSON_TYPE)) { uri ->
        if (uri != null) transfer.export(uri.toString(), library)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) transfer.read(uri.toString(), library)
    }

    IconButton(onClick = { open = true }) {
        Icon(painterResource(R.drawable.ic_more), stringResource(R.string.more_options))
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.export_details)) },
            onClick = {
                open = false
                export.launch(EXPORT_NAME)
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.import_details)) },
            onClick = {
                open = false
                import.launch(importTypes)
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.about_title)) },
            onClick = {
                open = false
                onAbout()
            },
        )
    }
}

@Composable
fun TransferDialogs(transfer: TransferViewModel) {
    val state by transfer.state.collectAsStateWithLifecycle()
    when (val current = state) {
        is TransferState.ConfirmImport -> ConfirmImportDialog(current.techniques.size, transfer)
        is TransferState.Rejected -> RejectedDialog(current, transfer::dismiss)
        is TransferState.Message -> AlertDialog(
            onDismissRequest = transfer::dismiss,
            confirmButton = { TextButton(transfer::dismiss) { Text(stringResource(R.string.ok)) } },
            text = { Text(stringResource(current.messageId)) },
        )

        TransferState.Idle -> Unit
    }
}

@Composable
private fun ConfirmImportDialog(count: Int, transfer: TransferViewModel) {
    AlertDialog(
        onDismissRequest = transfer::dismiss,
        title = { Text(pluralStringResource(R.plurals.import_title, count, count)) },
        text = { Text(stringResource(R.string.import_warning)) },
        confirmButton = { TextButton(transfer::confirmImport) { Text(stringResource(R.string.import_action)) } },
        dismissButton = { TextButton(transfer::dismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun RejectedDialog(state: TransferState.Rejected, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.import_rejected)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                state.problems.forEach { Text(stringResource(it.messageId, *it.args.toTypedArray())) }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}
