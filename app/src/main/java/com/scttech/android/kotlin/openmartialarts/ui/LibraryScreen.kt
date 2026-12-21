package com.scttech.android.kotlin.openmartialarts.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.CardImage
import com.scttech.android.kotlin.openmartialarts.data.CardImages
import com.scttech.android.kotlin.openmartialarts.data.Library
import com.scttech.android.kotlin.openmartialarts.model.BrowseGroup
import com.scttech.android.kotlin.openmartialarts.model.ClassPlan
import com.scttech.android.kotlin.openmartialarts.model.Location
import com.scttech.android.kotlin.openmartialarts.model.LogoShape
import com.scttech.android.kotlin.openmartialarts.model.RankTest
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique

private val LOGO_SIZE = 44.dp
private const val MAX_LOGO_ASPECT = 2.7f
val ABOUT_LOGO_SIZE = 120.dp

private enum class LibraryTab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    Browse(R.string.tab_browse, R.drawable.ic_browse),
    Search(R.string.tab_search, R.drawable.ic_search),
    Tests(R.string.tab_tests, R.drawable.ic_tests),
    Classes(R.string.tab_classes, R.drawable.ic_classes),
    Locations(R.string.tab_locations, R.drawable.ic_location),
}

/** Where tapping something in the library leads. */
class LibraryNavigationActions(
    val onOpenGroup: (BrowseGroup) -> Unit,
    val onOpenTechnique: (Technique) -> Unit,
    val onOpenTest: (RankTest) -> Unit,
    val onOpenClass: (ClassPlan) -> Unit,
    val onOpenLocation: (Location) -> Unit,
    val onOpenInstructors: () -> Unit,
    val onOpenAbout: () -> Unit,
)

@Composable
fun LibraryScreen(state: LibraryUiState.Ready, viewModels: AppViewModels, navigation: LibraryNavigationActions) {
    var tab by rememberSaveable { mutableStateOf(LibraryTab.Browse) }
    // Keeps each tab's scroll position while the other is showing.
    val tabStates = rememberSaveableStateHolder()
    Scaffold(
        topBar = {
            SchoolTopBar(state.library.school) {
                IconButton(onClick = navigation.onOpenInstructors) {
                    Icon(painterResource(R.drawable.ic_person), stringResource(R.string.instructors))
                }
                TransferMenu(viewModels.transfer, state.library, navigation.onOpenAbout)
            }
        },
        bottomBar = { TabBar(tabsFor(state.library), tab) { tab = it } },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            tabStates.SaveableStateProvider(tab) {
                when (tab) {
                    LibraryTab.Browse -> BrowseGrid(state, viewModels.cardImages, navigation.onOpenGroup)
                    LibraryTab.Search -> SearchTab(state, viewModels, navigation.onOpenTechnique)
                    LibraryTab.Tests -> TestList(state.library, state.learned, navigation.onOpenTest)
                    LibraryTab.Classes -> ClassList(state.library, navigation.onOpenClass)
                    LibraryTab.Locations -> LocationList(
                        state.library.school.locations,
                        state.library.school.schoolName,
                        HomeSchool(state.homeLocation, viewModels.library::setHomeLocation),
                        navigation.onOpenLocation,
                    )
                }
            }
        }
    }
    TransferDialogs(viewModels.transfer)
}

/** Tests, classes and locations are optional: a school that defines none gets no tab for them. */
private fun tabsFor(library: Library): List<LibraryTab> = LibraryTab.entries.filter { tab ->
    when (tab) {
        LibraryTab.Tests -> library.school.tests.isNotEmpty()
        LibraryTab.Classes -> library.school.classes.isNotEmpty()
        LibraryTab.Locations -> library.school.locations.isNotEmpty()
        LibraryTab.Browse, LibraryTab.Search -> true
    }
}

@Composable
private fun TabBar(tabs: List<LibraryTab>, selected: LibraryTab, onSelect: (LibraryTab) -> Unit) {
    NavigationBar {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

@Composable
private fun SearchTab(state: LibraryUiState.Ready, viewModels: AppViewModels, onOpen: (Technique) -> Unit) {
    val viewModel = viewModels.library
    Column(Modifier.fillMaxSize()) {
        SearchField(state.filter.query, viewModel::search)
        FilterBar(
            categories = state.library.school.categories,
            instructors = state.library.instructors,
            filter = state.filter,
            actions = FilterActions(
                onToggle = viewModel::toggle,
                onToggleInstructor = viewModel::toggleInstructor,
                onClear = viewModel::clearFilters,
                onToggleFavorites = viewModel::toggleFavoritesOnly,
            ),
        )
        TechniqueList(state.visible, state.library, viewModels.cardImages, onOpen)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolTopBar(school: School, actions: @Composable () -> Unit) {
    TopAppBar(
        colors = schoolTopBarColors(),
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SchoolLogo(school)
                Text(school.schoolName)
            }
        },
        actions = { actions() },
    )
}

/**
 * Logos are usually drawn for a light page, so they keep a white backing unless the school chooses
 * otherwise. Only the circle holds the logo to a square; the rest let a wide one be wide.
 */
@Composable
fun SchoolLogo(school: School, height: Dp = LOGO_SIZE) {
    val logo = painterResource(R.drawable.school_logo_header)
    val size = logo.intrinsicSize
    val background = parseColor(school.logoBackground)
    val frame = when (school.logoShape) {
        LogoShape.CIRCLE -> Modifier
            .size(height)
            .background(background, CircleShape)

        LogoShape.ROUNDED -> Modifier.wideLogo(size, height).background(background, MaterialTheme.shapes.small)
        LogoShape.SQUARE -> Modifier.wideLogo(size, height).background(background)
        else -> Modifier.wideLogo(size, height)
    }
    Image(logo, contentDescription = null, modifier = frame.padding(2.dp))
}

private fun Modifier.wideLogo(size: Size, height: Dp): Modifier =
    height(height).width(height * minOf(size.width / size.height, MAX_LOGO_ASPECT))

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        label = { Text(stringResource(R.string.search_techniques)) },
        singleLine = true,
    )
}

@Composable
fun TechniqueList(
    techniques: List<Technique>,
    library: Library,
    images: CardImages,
    onOpen: (Technique) -> Unit,
    trailing: @Composable (Technique) -> Unit = {},
) {
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                pluralStringResource(R.plurals.technique_count, techniques.size, techniques.size),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        items(techniques, key = { it.video }) { technique ->
            ListItem(
                onClick = { onOpen(technique) },
                leadingContent = { Thumbnail(technique.video, library.availableVideos, images) },
                supportingContent = { TagList(technique, library.school.categories) },
                trailingContent = { trailing(technique) },
            ) {
                Text(technique.title)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun Thumbnail(video: String, availableVideos: Set<String>, images: CardImages) {
    PackPicture(
        image = video.takeIf { it in availableVideos }?.let(CardImage::VideoFrame),
        images = images,
        modifier = Modifier
            .size(width = 96.dp, height = 54.dp)
            .clip(MaterialTheme.shapes.small),
    )
}
