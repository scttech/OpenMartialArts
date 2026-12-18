package com.scttech.android.kotlin.openmartialarts.data

import com.scttech.android.kotlin.openmartialarts.model.ExportedSection
import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import com.scttech.android.kotlin.openmartialarts.model.School
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
private val exportJson = Json {
    prettyPrint = true
    prettyPrintIndent = "  "
}

/** What the person using the app has saved for themselves, as opposed to technique details. */
data class PersonalData(
    val favorites: Set<String> = emptySet(),
    val sections: Map<String, SavedSection> = emptyMap(),
    val learned: Set<String> = emptySet(),
    val notes: Map<String, String> = emptyMap(),
)

val School.personalData: PersonalData
    get() = PersonalData(favorites.toSet(), repeatSections.mapValues { it.value.toSaved() }, learned.toSet(), notes)

/** The library as a school.json: usable as a backup, for import, or as the pack's own file. */
fun exportSchool(library: Library, personal: PersonalData = PersonalData()): String {
    val school = library.school.copy(
        techniques = library.techniques,
        favorites = personal.favorites.sorted(),
        repeatSections = personal.sections.toSortedMap().mapValues { ExportedSection.of(it.value) },
        learned = personal.learned.sorted(),
        notes = personal.notes.toSortedMap(),
    )
    return exportJson.encodeToString(School.serializer(), school)
}

/** Reads an exported file, also checking its tags against the categories this app actually has. */
fun parseImport(json: String, library: Library): ParseResult = when (val result = parseSchool(json)) {
    is ParseResult.Invalid -> result
    is ParseResult.Valid -> {
        val problems = result.school.techniques.flatMap { tagProblems(it, library.school.categories) }
        if (problems.isEmpty()) result else ParseResult.Invalid(problems)
    }
}
