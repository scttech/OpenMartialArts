package com.scttech.android.kotlin.openmartialarts.data

import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.ClassPlan
import com.scttech.android.kotlin.openmartialarts.model.TechniqueSet
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique

data class Library(
    val school: School,
    /** Every listed technique, then one per video file that school.json doesn't mention yet. */
    val techniques: List<Technique>,
    val availableVideos: Set<String>,
) {
    /** Everyone named as instructor on a technique, for filtering. */
    val instructors: List<String>
        get() = techniques.map { it.instructor.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    /** The set's techniques, in the order it lists them. */
    fun techniquesFor(set: TechniqueSet): List<Technique> = named(set.videos)

    /** What can come after [technique]. */
    fun followUps(technique: Technique): List<Technique> = named(technique.followUps)

    /** What [technique] can come after. */
    fun leadingTo(technique: Technique): List<Technique> = techniques.filter { technique.video in it.followUps }

    /** Newest first; those without a date follow, as listed. */
    val classPlans: List<ClassPlan>
        get() = school.classes.sortedByDescending { it.date }

    private fun named(videos: List<String>): List<Technique> {
        val byVideo = techniques.associateBy { it.video }
        return videos.distinct().mapNotNull { byVideo[it] }
    }
}

private val videoExtensions = setOf("mp4", "m4v", "mov", "webm", "mkv", "3gp")

private val digits = Regex("\\d+")
private const val DIGIT_WIDTH = 12

/** Orders 2.mp4 before 10.mp4. */
private val numberAware = compareBy<String> { name ->
    name.lowercase().replace(digits) { it.value.padStart(DIGIT_WIDTH, '0') }
}

fun buildLibrary(school: School, files: List<String>): Library {
    val videos = files.filter { it.substringAfterLast('.').lowercase() in videoExtensions }.toSet()
    val listed = school.techniques.map { it.video }.toSet()
    val untagged = (videos - listed).sortedWith(numberAware).map { file ->
        val name = file.substringBeforeLast('.').replace('-', ' ').replace('_', ' ')
        Technique(title = name.replaceFirstChar { it.uppercase() }, video = file)
    }
    return Library(school, school.techniques + untagged, videos)
}

/** Tests, classes and follow-ups naming a video that is neither listed under techniques nor in the videos folder. */
fun linkProblems(library: Library): List<SchoolProblem> {
    val known = library.techniques.map { it.video }.toSet()
    val school = library.school
    val links = school.tests.map { it.name to it.videos } +
        school.classes.map { it.name to it.videos } +
        library.techniques.map { it.title to it.followUps }
    return links.flatMap { (from, videos) ->
        videos.filterNot { it in known }.map { SchoolProblem(R.string.problem_link_video, listOf(from, it)) }
    }
}

/** This library with the in-app edits laid over it. */
fun Library.withEdits(edits: List<Technique>): Library {
    val byVideo = edits.associateBy { it.video }
    val known = techniques.map { it.video }.toSet()
    // Follow-ups aren't edited in the app, so an edit keeps the school's.
    val merged = techniques.map { byVideo[it.video]?.copy(followUps = it.followUps) ?: it } + edits.filterNot { it.video in known }
    return copy(techniques = merged.map { it.keepingTagsIn(school.categories) })
}

/** Drops tags that a later change to school.json removed, so exports stay valid. */
private fun Technique.keepingTagsIn(categories: List<Category>): Technique {
    val allowed = categories.associate { it.name to it.values.toSet() }
    val kept = tags.mapValues { (name, values) -> values.filter { it in allowed[name].orEmpty() } }
    return copy(tags = kept.filterValues { it.isNotEmpty() })
}
