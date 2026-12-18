package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.CardImage
import com.scttech.android.kotlin.openmartialarts.data.CardImages
import com.scttech.android.kotlin.openmartialarts.model.BrowseGroup
import com.scttech.android.kotlin.openmartialarts.model.GroupKind
import com.scttech.android.kotlin.openmartialarts.model.browseCategory
import com.scttech.android.kotlin.openmartialarts.model.browseGroups

private const val IMAGE_ASPECT = 4f / 3f

@Composable
fun BrowseGrid(state: LibraryUiState.Ready, images: CardImages, onOpen: (BrowseGroup) -> Unit) {
    val library = state.library
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(browseGroups(library.school.browseCategory, library.techniques, state.favorites, state.recent)) { group ->
            GroupCard(group, cardImage(group, library.availableVideos), images) { onOpen(group) }
        }
    }
}

/** The school's picture for the group, or else a frame from its first video. */
private fun cardImage(group: BrowseGroup, videos: Set<String>): CardImage? =
    group.image?.let(CardImage::Picture)
        ?: group.techniques.firstOrNull { it.video in videos }?.let { CardImage.VideoFrame(it.video) }

@Composable
fun groupTitle(value: String?, kind: GroupKind): String = when (kind) {
    GroupKind.Favorites -> stringResource(R.string.favorites)
    GroupKind.Recent -> stringResource(R.string.recently_watched)
    GroupKind.Category -> value ?: stringResource(R.string.uncategorized)
}

@Composable
private fun GroupCard(group: BrowseGroup, image: CardImage?, images: CardImages, onClick: () -> Unit) {
    Card(onClick = onClick) {
        PackPicture(
            image,
            images,
            Modifier
                .fillMaxWidth()
                .aspectRatio(IMAGE_ASPECT),
        )
        Column(Modifier.padding(12.dp)) {
            Text(groupTitle(group.value, group.kind), style = MaterialTheme.typography.titleMedium)
            val count = group.techniques.size
            Text(
                pluralStringResource(R.plurals.technique_count, count, count),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
