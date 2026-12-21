package com.scttech.android.kotlin.openmartialarts.data

import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Appearance
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.LogoShape
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface ParseResult {
    data class Valid(val school: School) : ParseResult
    data class Invalid(val problems: List<SchoolProblem>) : ParseResult
}

private val hexColor = Regex("#[0-9a-fA-F]{6}")

fun parseSchool(json: String): ParseResult {
    val school = try {
        Json.decodeFromString<School>(json)
    } catch (e: SerializationException) {
        return ParseResult.Invalid(
            listOf(SchoolProblem(R.string.problem_unreadable, listOf(e.message.orEmpty()))),
        )
    }
    val problems = colorProblems(school) + appearanceProblems(school) + logoProblems(school) + addressProblems(school) + duplicateProblems(school) + dateProblems(school) +
        browseProblems(school) + sectionProblems(school) + scheduleProblems(school) +
        school.techniques.flatMap { tagProblems(it, school.categories) }
    return if (problems.isEmpty()) ParseResult.Valid(school) else ParseResult.Invalid(problems)
}

private fun appearanceProblems(school: School): List<SchoolProblem> =
    listOf(school.appearance).filterNot { it in Appearance.ALL }
        .map { SchoolProblem(R.string.problem_appearance, listOf(it)) }

/** Only web addresses are opened, so a school.json can't send people to another kind of link. */
private fun addressProblems(school: School): List<SchoolProblem> =
    school.about.addresses.filterNot { it.startsWith("https://") || it.startsWith("http://") }
        .map { SchoolProblem(R.string.problem_address, listOf(it)) }

private fun logoProblems(school: School): List<SchoolProblem> =
    listOf(school.logoShape).filterNot { it in LogoShape.ALL }
        .map { SchoolProblem(R.string.problem_logo_shape, listOf(it)) }

private fun themeColors(school: School): List<String> = with(school.darkColors) {
    listOfNotNull(
        school.primaryColor,
        school.secondaryColor,
        school.backgroundColor,
        school.barColor,
        school.logoBackground,
        primaryColor,
        secondaryColor,
        backgroundColor,
        barColor,
    )
}

private fun colorProblems(school: School): List<SchoolProblem> =
    (themeColors(school) + school.categories.flatMap { it.colors.values })
        .filterNot { hexColor.matches(it) }
        .map { SchoolProblem(R.string.problem_color, listOf(it)) }

private fun sectionProblems(school: School): List<SchoolProblem> =
    school.repeatSections.filterValues { !it.isValid }.keys
        .map { SchoolProblem(R.string.problem_section, listOf(it)) }

private fun scheduleProblems(school: School): List<SchoolProblem> = school.locations.flatMap { location ->
    location.schedule.filterNot { it.isValid }.map {
        SchoolProblem(R.string.problem_class_time, listOf(location.name, it.day, it.start, it.end))
    }
}

private fun browseProblems(school: School): List<SchoolProblem> {
    val names = school.categories.map { it.name }
    val unknownCategory = listOfNotNull(school.browseBy?.takeIf { it !in names })
        .map { SchoolProblem(R.string.problem_browse_category, listOf(it)) }
    val unknownImages = school.categories.flatMap { category ->
        (category.images.keys - category.values.toSet())
            .map { SchoolProblem(R.string.problem_image_value, listOf(it, category.name)) }
    }
    return unknownCategory + unknownImages
}

private fun dateProblems(school: School): List<SchoolProblem> =
    (school.techniques.map { it.title to it.date } + school.classes.map { it.name to it.date })
        .filterNot { (_, date) -> date.isEmpty() || isDate(date) }
        .map { (name, date) -> SchoolProblem(R.string.problem_date, listOf(name, date)) }

private fun isDate(text: String): Boolean = try {
    LocalDate.parse(text)
    true
} catch (_: DateTimeParseException) {
    false
}

private fun duplicateProblems(school: School): List<SchoolProblem> =
    duplicates(school.techniques.flatMap { it.videos } + school.instructors.map { it.video }.filter { it.isNotEmpty() })
        .map { SchoolProblem(R.string.problem_duplicate_video, listOf(it)) } +
        duplicates(school.categories.map { it.name })
            .map { SchoolProblem(R.string.problem_duplicate_category, listOf(it)) } +
        duplicates(school.tests.map { it.name })
            .map { SchoolProblem(R.string.problem_duplicate_test, listOf(it)) } +
        duplicates(school.classes.map { it.name })
            .map { SchoolProblem(R.string.problem_duplicate_class, listOf(it)) } +
        duplicates(school.locations.map { it.name })
            .map { SchoolProblem(R.string.problem_duplicate_location, listOf(it)) } +
        duplicates(school.instructors.map { it.key })
            .map { SchoolProblem(R.string.problem_duplicate_instructor, listOf(it)) }

private fun duplicates(names: List<String>): List<String> =
    names.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.toList()

fun tagProblems(technique: Technique, categories: List<Category>): List<SchoolProblem> =
    technique.tags.flatMap { (name, values) ->
        val category = categories.find { it.name == name }
        if (category == null) {
            listOf(SchoolProblem(R.string.problem_unknown_category, listOf(technique.title, name)))
        } else {
            values.filterNot { it in category.values }
                .map { SchoolProblem(R.string.problem_unknown_value, listOf(technique.title, it, name)) }
        }
    }
