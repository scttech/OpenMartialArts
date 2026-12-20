package com.scttech.android.kotlin.openmartialarts.data

import com.scttech.android.kotlin.openmartialarts.R
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.ClassPlan
import com.scttech.android.kotlin.openmartialarts.model.TechniqueSet
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique

data class Library(
    val school: School,
    /**
     * Every listed technique, then one per video file that school.json doesn't list as one. This includes
     * those that are angles of another, so they come back if the angle is removed.
     */
    val entries: List<Technique>,
    val availableVideos: Set<String>,
    /** Instructors' introductions, which aren't techniques. As school.json has them, whatever is edited later. */
    val introVideos: Set<String> = school.instructors.map { it.video }.filter { it.isNotEmpty() }.toSet(),
) {
    /** What's shown: the entries that aren't another technique's angle. */
    val techniques: List<Technique> = entries.filterNot { it.video in introVideos }.withoutAngles()

    /** Videos that could be added to [draft] as another angle. */
    fun angleChoices(draft: Technique): List<Technique> {
        val taken = techniques.filter { it.video != draft.video }.flatMap { technique -> technique.otherAngles.map { it.video } }
        val unavailable = taken.toSet() + draft.videos + introVideos
        return entries.filter { it.video in availableVideos && it.video !in unavailable && it.otherAngles.isEmpty() }
    }

    /** Everyone named as instructor on a technique, for filtering. */
    val instructors: List<String>
        get() = techniques.map { it.instructor.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    /** The set's techniques, in the order it lists them. */
    fun techniquesFor(set: TechniqueSet): List<Technique> = named(set.videos)

    /** What can come after [technique]. */
    fun followUps(technique: Technique): List<Technique> = named(technique.followUps)

    /** What [technique] can come after. */
    fun leadingTo(technique: Technique): List<Technique> =
        techniques.filter { other -> other.followUps.any { it in technique.videos } }

    /** Newest first; those without a date follow, as listed. */
    val classPlans: List<ClassPlan>
        get() = school.classes.sortedByDescending { it.date }

    /** A video that's an angle stands for the technique it belongs to. */
    private fun named(videos: List<String>): List<Technique> {
        val byVideo = techniques.flatMap { technique -> technique.videos.map { it to technique } }.toMap()
        return videos.mapNotNull { byVideo[it] }.distinct()
    }
}

private val videoExtensions = setOf("mp4", "m4v", "mov", "webm", "mkv", "3gp")

private val digits = Regex("\\d+")
private const val DIGIT_WIDTH = 12

/** Orders 2.mp4 before 10.mp4. */
private val numberAware = compareBy<String> { name ->
    name.lowercase().replace(digits) { it.value.padStart(DIGIT_WIDTH, '0') }
}

/** An angle's own angles go with it, and where two claim each other the first listed wins. */
private fun List<Technique>.withoutAngles(): List<Technique> {
    val claimed = mutableSetOf<String>()
    forEach { if (it.video !in claimed) claimed += it.videos - it.video }
    return filterNot { it.video in claimed }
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
    val known = (library.entries + library.techniques).flatMap { it.videos }.toSet()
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
    val known = entries.map { it.video }.toSet()
    val merged = entries.map { entry -> byVideo[entry.video]?.over(entry) ?: entry } + edits.filterNot { it.video in known }
    return copy(entries = merged.map { it.keepingTagsIn(school.categories) })
}

/**
 * Follow-ups and syncing aren't edited in the app, so an edit keeps the school's, as it does angles it says
 * nothing about.
 */
private fun Technique.over(entry: Technique): Technique =
    copy(followUps = entry.followUps, syncedAngles = entry.syncedAngles, angles = angles ?: entry.angles)

/** Drops tags that a later change to school.json removed, so exports stay valid. */
private fun Technique.keepingTagsIn(categories: List<Category>): Technique {
    val allowed = categories.associate { it.name to it.values.toSet() }
    val kept = tags.mapValues { (name, values) -> values.filter { it in allowed[name].orEmpty() } }
    return copy(tags = kept.filterValues { it.isNotEmpty() })
}
