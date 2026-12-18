package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.TechniqueFilter

class FilterActions(
    val onToggle: (String, String) -> Unit,
    val onToggleInstructor: (String) -> Unit,
    val onClear: () -> Unit,
    val onToggleFavorites: () -> Unit,
)

/** A drop-down chip for instructors, then one per configured category. */
@Composable
fun FilterBar(
    categories: List<Category>,
    instructors: List<String>,
    filter: TechniqueFilter,
    actions: FilterActions,
) {
    // A selected name stays listed, so it can be unticked even after its last technique is edited.
    val names = (instructors + filter.instructors).distinct()
    val instructorCategory = Category(stringResource(R.string.instructor), names)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = filter.favoritesOnly,
                onClick = actions.onToggleFavorites,
                label = { Text(stringResource(R.string.favorites)) },
            )
        }
        if (names.isNotEmpty()) {
            item { CategoryChip(instructorCategory, filter.instructors, actions.onToggleInstructor) }
        }
        items(categories, key = { it.name }) { category ->
            CategoryChip(category, filter.selected[category.name].orEmpty()) { actions.onToggle(category.name, it) }
        }
        if (filter.isActive) {
            item { TextButton(onClick = actions.onClear) { Text(stringResource(R.string.clear_filters)) } }
        }
    }
}

@Composable
private fun CategoryChip(category: Category, selected: Set<String>, onToggle: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected.isNotEmpty(),
            onClick = { open = true },
            label = { Text(chipLabel(category.name, selected)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            category.values.forEach { value ->
                ValueItem(value, category.colors[value], value in selected) { onToggle(value) }
            }
        }
    }
}

@Composable
private fun chipLabel(name: String, selected: Set<String>): String = when (selected.size) {
    0 -> name
    1 -> stringResource(R.string.filter_one, name, selected.first())
    else -> stringResource(R.string.filter_many, name, selected.size)
}

@Composable
private fun ValueItem(value: String, color: String?, checked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(value) },
        onClick = onClick,
        leadingIcon = { Checkbox(checked = checked, onCheckedChange = null) },
        trailingIcon = color?.let { { ColorDot(it) } },
    )
}
