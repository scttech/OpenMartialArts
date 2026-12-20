package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.CardImages
import com.scttech.android.kotlin.openmartialarts.model.GroupKind
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.browseCategory
import com.scttech.android.kotlin.openmartialarts.model.browseGroups

/** Which card was opened. */
class ShownGroup(val value: String?, val kind: GroupKind)

/** The techniques behind one card. */
@Composable
fun GroupScreen(
    state: LibraryUiState.Ready,
    shown: ShownGroup,
    images: CardImages,
    onBack: () -> Unit,
    onOpen: (Technique) -> Unit,
) {
    val library = state.library
    // Looked up each time, as editing or unstarring a technique can move it off this card.
    val group = browseGroups(library.school.browseCategory, library.techniques, state.favorites, state.recent)
        .find { it.value == shown.value && it.kind == shown.kind }
    Scaffold(
        topBar = { BackTopBar(groupTitle(shown.value, shown.kind), onBack) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            TechniqueList(group?.techniques.orEmpty(), library, images, onOpen)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        colors = schoolTopBarColors(),
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
            }
        },
    )
}
