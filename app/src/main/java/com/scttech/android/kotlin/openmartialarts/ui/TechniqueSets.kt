package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.data.CardImages
import com.scttech.android.kotlin.openmartialarts.data.Library
import com.scttech.android.kotlin.openmartialarts.model.ClassPlan
import com.scttech.android.kotlin.openmartialarts.model.RankTest
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.TechniqueSet

/** The school's tests, in the order school.json lists them. */
@Composable
fun TestList(library: Library, learned: Set<String>, onOpen: (RankTest) -> Unit) {
    SetList(library.school.tests, { progressText(library.techniquesFor(it), learned) }, onOpen)
}

/** The class plans, newest first. */
@Composable
fun ClassList(library: Library, onOpen: (ClassPlan) -> Unit) {
    SetList(library.classPlans, { classSummary(it, library.techniquesFor(it).size) }, onOpen)
}

@Composable
private fun <T : TechniqueSet> SetList(sets: List<T>, summary: @Composable (T) -> String, onOpen: (T) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(sets, key = { it.name }) { set ->
            ListItem(
                onClick = { onOpen(set) },
                supportingContent = { Text(summary(set)) },
            ) {
                Text(set.name)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun classSummary(plan: ClassPlan, count: Int): String {
    val techniques = pluralStringResource(R.plurals.technique_count, count, count)
    return if (plan.date.isEmpty()) {
        techniques
    } else {
        stringResource(R.string.class_summary, formatDate(plan.date), techniques)
    }
}

@Composable
private fun progressText(techniques: List<Technique>, learned: Set<String>): String =
    pluralStringResource(
        R.plurals.test_progress,
        techniques.size,
        techniques.count { it.video in learned },
        techniques.size,
    )

class TestActions(
    val onBack: () -> Unit,
    val onOpen: (Technique) -> Unit,
    val onSetLearned: (video: String, learned: Boolean) -> Unit,
)

/** What one test covers, with a check for each technique learned. */
@Composable
fun TestScreen(state: LibraryUiState.Ready, name: String, images: CardImages, actions: TestActions) {
    val library = state.library
    val test = library.school.tests.find { it.name == name } ?: return
    Scaffold(topBar = { BackTopBar(test.name, actions.onBack) }) { padding ->
        Column(Modifier.padding(padding)) {
            SetSummary(test.description, progressText(library.techniquesFor(test), state.learned))
            TechniqueList(library.techniquesFor(test), library, images, actions.onOpen) { technique ->
                LearnedCheckbox(technique, technique.video in state.learned, actions.onSetLearned)
            }
        }
    }
}

/** What one class covers. */
@Composable
fun ClassScreen(
    library: Library,
    name: String,
    images: CardImages,
    onBack: () -> Unit,
    onOpen: (Technique) -> Unit,
) {
    val plan = library.school.classes.find { it.name == name } ?: return
    Scaffold(topBar = { BackTopBar(plan.name, onBack) }) { padding ->
        Column(Modifier.padding(padding)) {
            val date = if (plan.date.isEmpty()) "" else formatDate(plan.date)
            SetSummary(plan.description, date)
            TechniqueList(library.techniquesFor(plan), library, images, onOpen)
        }
    }
}

@Composable
private fun SetSummary(description: String, detail: String) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (description.isNotBlank()) Text(description, style = MaterialTheme.typography.bodyMedium)
        if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun LearnedCheckbox(technique: Technique, checked: Boolean, onSet: (String, Boolean) -> Unit) {
    val label = stringResource(R.string.learned_label, technique.title)
    Checkbox(
        checked = checked,
        onCheckedChange = { onSet(technique.video, it) },
        modifier = Modifier.semantics { contentDescription = label },
    )
}
