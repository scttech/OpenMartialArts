package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.scttech.android.kotlin.openmartialarts.data.CardImages
import com.scttech.android.kotlin.openmartialarts.data.Library
import com.scttech.android.kotlin.openmartialarts.model.GroupKind
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.browseCategory
import com.scttech.android.kotlin.openmartialarts.model.nextUncategorized
import kotlinx.serialization.Serializable

@Serializable
private data object LibraryRoute

@Serializable
private data object AboutRoute

/** A Browse card; see [ShownGroup]. */
@Serializable
private data class GroupRoute(val value: String?, val kind: GroupKind)

/** Techniques are identified by their video, which stays put when they're renamed. */
@Serializable
private data class TechniqueRoute(val video: String)

@Serializable
private data class TestRoute(val name: String)

@Serializable
private data class ClassRoute(val name: String)

@Serializable
private data class LocationRoute(val name: String)

@Serializable
private data class EditRoute(val video: String)

/** [video] identifies the technique, and [angle] is the one to compare against. */
@Serializable
private data class CompareRoute(val video: String, val angle: String)

/** The view models that live as long as the activity. */
class AppViewModels(
    val library: LibraryViewModel,
    val playbackSettings: PlaybackSettingsViewModel,
    val transfer: TransferViewModel,
    val cardImages: CardImages,
    val compare: CompareViewModel,
)

@Composable
fun SchoolApp(viewModels: AppViewModels) {
    val state by viewModels.library.uiState.collectAsStateWithLifecycle()
    val ready = state as? LibraryUiState.Ready
    SchoolTheme(ready?.library?.school) {
        Surface(Modifier.fillMaxSize()) {
            when (val current = state) {
                LibraryUiState.Loading -> Loading()
                is LibraryUiState.Failed -> ProblemsScreen(current.problems)
                is LibraryUiState.Ready -> LibraryNavigation(current, viewModels)
            }
        }
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun LibraryNavigation(state: LibraryUiState.Ready, viewModels: AppViewModels) {
    val navController = rememberNavController()
    NavHost(navController, startDestination = LibraryRoute) {
        composable<LibraryRoute> {
            val actions = LibraryNavigationActions(
                onOpenGroup = { navController.navigate(GroupRoute(it.value, it.kind)) },
                onOpenTechnique = { navController.navigate(TechniqueRoute(it.video)) },
                onOpenTest = { navController.navigate(TestRoute(it.name)) },
                onOpenClass = { navController.navigate(ClassRoute(it.name)) },
                onOpenLocation = { navController.navigate(LocationRoute(it.name)) },
                onOpenInstructors = dropUnlessResumed { navController.navigate(InstructorsRoute) },
                onOpenAbout = dropUnlessResumed { navController.navigate(AboutRoute) },
            )
            LibraryScreen(state, viewModels, actions)
        }
        composable<GroupRoute> { entry ->
            GroupScreen(
                state = state,
                shown = entry.toRoute<GroupRoute>().let { ShownGroup(it.value, it.kind) },
                images = viewModels.cardImages,
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpen = { navController.navigate(TechniqueRoute(it.video)) },
            )
        }
        composable<TestRoute> { entry ->
            TestScreen(
                state = state,
                name = entry.toRoute<TestRoute>().name,
                images = viewModels.cardImages,
                actions = TestActions(
                    onBack = dropUnlessResumed { navController.popBackStack() },
                    onOpen = { navController.navigate(TechniqueRoute(it.video)) },
                    onSetLearned = viewModels.library::setLearned,
                ),
            )
        }
        composable<ClassRoute> { entry ->
            ClassScreen(
                library = state.library,
                name = entry.toRoute<ClassRoute>().name,
                images = viewModels.cardImages,
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpen = { navController.navigate(TechniqueRoute(it.video)) },
            )
        }
        composable<LocationRoute> { entry ->
            val name = entry.toRoute<LocationRoute>().name
            state.library.school.locations.find { it.name == name }?.let {
                val home = HomeSchool(state.homeLocation, viewModels.library::setHomeLocation)
                LocationScreen(
                    location = it,
                    schoolName = state.library.school.schoolName,
                    home = home.takeIf { state.library.school.locations.size > 1 },
                    onBack = dropUnlessResumed { navController.popBackStack() },
                )
            }
        }
        composable<AboutRoute> {
            AboutScreen(state.library.school, onBack = dropUnlessResumed { navController.popBackStack() })
        }
        instructorScreens(state, viewModels.library, navController)
        composable<TechniqueRoute> { entry ->
            val video = entry.toRoute<TechniqueRoute>().video
            TechniqueDestination(state, video, viewModels, navController)
        }
        composable<CompareRoute> { entry ->
            val route = entry.toRoute<CompareRoute>()
            state.library.techniques.find { it.video == route.video }?.let {
                CompareScreen(
                    technique = it,
                    referenceUri = viewModels.library.videoUri(route.angle),
                    viewModel = viewModels.compare,
                    onBack = dropUnlessResumed { navController.popBackStack() },
                )
            }
        }
        composable<EditRoute> { entry ->
            val video = entry.toRoute<EditRoute>().video
            EditDestination(state.library, video, viewModels, navController)
        }
    }
}

@Composable
private fun EditDestination(
    library: Library,
    video: String,
    viewModels: AppViewModels,
    navController: NavController,
) {
    val viewModel = viewModels.library
    val technique = library.techniques.find { it.video == video } ?: return
    val actions = EditActions(
        onSave = viewModel::save,
        onClose = dropUnlessResumed { navController.popBackStack() },
        onNext = nextEdit(library, video, navController),
    )
    EditTechniqueScreen(
        original = technique,
        categories = library.school.categories,
        videoUri = video.takeIf { it in library.availableVideos }?.let(viewModel::videoUri),
        angles = AngleSources(library::angleChoices, viewModels.cardImages),
        actions = actions,
    )
}

/** Where "save and next" goes, given what's being saved: not to a video that has just become its angle. */
@Composable
private fun nextEdit(library: Library, video: String, navController: NavController): (Technique) -> (() -> Unit)? {
    val lifecycleOwner = LocalLifecycleOwner.current
    return { draft ->
        val remaining = library.techniques.filterNot { it.video != video && it.video in draft.videos }
        nextUncategorized(library.school.browseCategory, remaining, video)?.let { next ->
            {
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    navController.editInstead(next.video)
                }
            }
        }
    }
}

/** Swaps the technique being edited, so going back shows the new one and then the list. */
private fun NavController.editInstead(video: String) {
    navigate(TechniqueRoute(video)) { popUpTo<TechniqueRoute> { inclusive = true } }
    navigate(EditRoute(video))
}

@Composable
private fun TechniqueDestination(
    state: LibraryUiState.Ready,
    video: String,
    viewModels: AppViewModels,
    navController: NavController,
) {
    val library = state.library
    val technique = library.techniques.find { it.video == video } ?: return
    val isFavorite = video in state.favorites
    // Only a video counts as watched.
    LaunchedEffect(video) {
        if (video in library.availableVideos) viewModels.library.addRecent(video)
    }
    val actions = TechniqueActions(
        note = state.notes[video].orEmpty(),
        onSaveNote = { viewModels.library.setNote(video, it) },
        related = RelatedTechniques(library.followUps(technique), library.leadingTo(technique)) {
            navController.navigate(TechniqueRoute(it.video))
        },
        isFavorite = isFavorite,
        onToggleFavorite = { viewModels.library.setFavorite(video, !isFavorite) },
        onBack = dropUnlessResumed { navController.popBackStack() },
        onEdit = dropUnlessResumed { navController.navigate(EditRoute(video)) },
        onCompare = { angle -> navController.navigate(CompareRoute(video, angle)) { launchSingleTop = true } },
    )
    TechniqueScreen(
        technique = technique,
        school = library.school,
        videoUri = { shown -> shown.takeIf { it in library.availableVideos }?.let(viewModels.library::videoUri) },
        playbackSettings = viewModels.playbackSettings,
        actions = actions,
    )
}
