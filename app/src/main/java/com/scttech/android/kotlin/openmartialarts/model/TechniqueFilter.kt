package com.scttech.android.kotlin.openmartialarts.model

data class TechniqueFilter(
    val query: String = "",
    val selected: Map<String, Set<String>> = emptyMap(),
    val instructors: Set<String> = emptySet(),
    val favoritesOnly: Boolean = false,
) {
    val isActive: Boolean get() =
        query.isNotBlank() || selected.isNotEmpty() || instructors.isNotEmpty() || favoritesOnly

    fun toggleInstructor(name: String): TechniqueFilter =
        copy(instructors = if (name in instructors) instructors - name else instructors + name)

    fun toggle(category: String, value: String): TechniqueFilter {
        val current = selected[category].orEmpty()
        val updated = if (value in current) current - value else current + value
        return copy(selected = if (updated.isEmpty()) selected - category else selected + (category to updated))
    }

    /** Any value within a category matches; every category with a selection must match. */
    fun matches(technique: Technique): Boolean =
        matchesQuery(technique) && matchesInstructor(technique) && selected.all { (category, values) ->
            technique.tags[category].orEmpty().any { it in values }
        }

    private fun matchesInstructor(technique: Technique): Boolean =
        instructors.isEmpty() || technique.instructor.trim() in instructors

    private fun matchesQuery(technique: Technique): Boolean {
        val text = with(technique) {
            listOf(title, description, date, instructor, partner) + keywords + tags.values.flatten()
        }
        return query.trim().split(' ').all { word -> text.any { it.contains(word, ignoreCase = true) } }
    }
}
