package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Technique

/** Who and when; only what has been filled in. */
@Composable
fun TechniqueInfo(technique: Technique, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val date = technique.date.takeIf { it.isNotEmpty() }?.let(::formatDate).orEmpty()
        InfoLine(R.string.date_line, date)
        InfoLine(R.string.instructor_line, technique.instructor)
        InfoLine(R.string.partner_line, technique.partner)
    }
}

@Composable
private fun InfoLine(@StringRes format: Int, value: String) {
    if (value.isNotEmpty()) {
        Text(stringResource(format, value), style = MaterialTheme.typography.bodyMedium)
    }
}
