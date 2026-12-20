package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Instructor
import kotlinx.serialization.Serializable

private const val MAX_VIDEO_HEIGHT = 0.5f

@Serializable
data object InstructorsRoute

@Serializable
private data class InstructorRoute(val key: String)

/** A null [key] adds someone new. */
@Serializable
private data class EditInstructorRoute(val key: String? = null)

/** The list of instructors, one instructor, and the form for changing them. */
fun NavGraphBuilder.instructorScreens(
    state: LibraryUiState.Ready,
    viewModel: LibraryViewModel,
    navController: NavController,
) {
    composable<InstructorsRoute> {
        InstructorList(
            instructors = state.library.school.instructors,
            onBack = dropUnlessResumed { navController.popBackStack() },
            onOpen = { navController.navigate(InstructorRoute(it.key)) },
            onAdd = dropUnlessResumed { navController.navigate(EditInstructorRoute()) },
        )
    }
    composable<InstructorRoute> { entry ->
        val key = entry.toRoute<InstructorRoute>().key
        state.library.school.instructors.find { it.key == key }?.let { instructor ->
            InstructorProfile(
                instructor = instructor,
                videoUri = viewModel.introUri(instructor.video, state.library),
                onBack = dropUnlessResumed { navController.popBackStack() },
                onEdit = dropUnlessResumed { navController.navigate(EditInstructorRoute(key)) },
            )
        }
    }
    composable<EditInstructorRoute> { entry ->
        val key = entry.toRoute<EditInstructorRoute>().key
        val original = state.library.school.instructors.find { it.key == key }
        // Someone just deleted isn't there to edit any more.
        if (key == null || original != null) {
            EditInstructorScreen(
                original = original,
                videos = IntroVideos(
                    newRecording = viewModel::newRecording,
                    playbackUri = { viewModel.introUri(it, state.library) },
                    shareUri = viewModel::shareUri,
                ),
                actions = EditInstructorActions(
                    onSave = viewModel::saveInstructor,
                    onClose = dropUnlessResumed { navController.popBackStack() },
                    onDeleted = dropUnlessResumed { navController.popBackStack(InstructorsRoute, inclusive = false) },
                ),
            )
        }
    }
}

@Composable
private fun InstructorList(
    instructors: List<Instructor>,
    onBack: () -> Unit,
    onOpen: (Instructor) -> Unit,
    onAdd: () -> Unit,
) {
    Scaffold(topBar = { BackTopBar(stringResource(R.string.instructors), onBack) }) { padding ->
        LazyColumn(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            items(instructors, key = { it.key }) { instructor ->
                ListItem(
                    onClick = { onOpen(instructor) },
                    supportingContent = { Text(instructor.rank) },
                ) {
                    Text(instructor.name)
                }
                HorizontalDivider()
            }
            item {
                Button(onClick = onAdd, modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.add_instructor))
                }
            }
        }
    }
}

@Composable
private fun InstructorProfile(instructor: Instructor, videoUri: String?, onBack: () -> Unit, onEdit: () -> Unit) {
    Scaffold(topBar = { BackTopBar(instructor.name, onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            videoUri?.let { IntroPlayer(it) }
            Column(Modifier.padding(16.dp)) {
                Text(instructor.rank, style = MaterialTheme.typography.titleMedium)
                Text(instructor.bio, style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = onEdit) { Text(stringResource(R.string.edit_instructor)) }
            }
        }
    }
}

@Composable
fun IntroPlayer(uri: String) {
    val playback = rememberPlayback(uri)
    val windowHeight = LocalWindowInfo.current.containerDpSize.height
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        VideoPlayer(
            playback,
            fullScreen = false,
            onFullScreenChange = null,
            modifier = Modifier
                .heightIn(max = windowHeight * MAX_VIDEO_HEIGHT)
                .aspectRatio(playback.aspectRatio),
        )
    }
}
