package com.scttech.android.kotlin.openmartialarts.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Technique

/** The techniques either side of one in a chain. */
class RelatedTechniques(
    val followUps: List<Technique>,
    val leadingTo: List<Technique>,
    val onOpen: (Technique) -> Unit,
)

@Composable
fun RelatedSection(related: RelatedTechniques) {
    Column {
        TechniqueLinks(R.string.follow_ups, related.followUps, related.onOpen)
        TechniqueLinks(R.string.leads_here, related.leadingTo, related.onOpen)
    }
}

@Composable
private fun TechniqueLinks(@StringRes heading: Int, techniques: List<Technique>, onOpen: (Technique) -> Unit) {
    if (techniques.isEmpty()) return
    Text(
        stringResource(heading),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
        style = MaterialTheme.typography.titleMedium,
    )
    techniques.forEach { technique ->
        ListItem(onClick = { onOpen(technique) }) { Text(technique.title) }
    }
}
