package com.scttech.android.kotlin.openmartialarts.model

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.Serializable

/** The contents of school.json. */
@Serializable
data class School(
    val schoolName: String,
    val applicationId: String? = null,
    val iconBackgroundColor: String? = null,
    val primaryColor: String = "#1E3A5F",
    val categories: List<Category> = emptyList(),
    /** Name of the category whose values become the cards on the Browse tab. */
    val browseBy: String? = null,
    val techniques: List<Technique> = emptyList(),
    /** Rank tests, in the order to show them. Without any, the app has no Tests tab. */
    val tests: List<RankTest> = emptyList(),
    /** Class plans. Without any, the app has no Classes tab. */
    val classes: List<ClassPlan> = emptyList(),
    /** Where the school teaches, and when. Without any, the app has no Locations tab. */
    val locations: List<Location> = emptyList(),
    /** Starred videos. Only exported files have these four; they're read by importing. */
    val favorites: List<String> = emptyList(),
    /** Video file name to its repeat section. */
    val repeatSections: Map<String, ExportedSection> = emptyMap(),
    /** Videos checked off as learned. */
    val learned: List<String> = emptyList(),
    /** Video file name to the person's own notes on it. */
    val notes: Map<String, String> = emptyMap(),
)

/** A named list of techniques the school has put together. */
sealed interface TechniqueSet {
    val name: String

    /** Video file names, in the order to show them. */
    val videos: List<String>
    val description: String
}

/** What a student has to know for one rank or test. */
@Serializable
data class RankTest(
    override val name: String,
    override val videos: List<String>,
    override val description: String = "",
) : TechniqueSet

/** What one class, or one week of them, covers. */
@Serializable
data class ClassPlan(
    override val name: String,
    override val videos: List<String>,
    override val description: String = "",
    /** When it's taught, as YYYY-MM-DD. */
    val date: String = "",
) : TechniqueSet

/** A [SavedSection] as written in a file. */
@Serializable
data class ExportedSection(val startMillis: Long, val endMillis: Long, val enabled: Boolean = true) {
    val isValid: Boolean
        get() = startMillis >= 0 && endMillis - startMillis >= Section.MIN_LENGTH.inWholeMilliseconds

    fun toSaved(): SavedSection = SavedSection(Section(startMillis.milliseconds, endMillis.milliseconds), enabled)

    companion object {
        fun of(saved: SavedSection): ExportedSection = ExportedSection(
            saved.section.start.inWholeMilliseconds,
            saved.section.end.inWholeMilliseconds,
            saved.enabled,
        )
    }
}

/** A way of organizing techniques, e.g. "Belt" or "Position". */
@Serializable
data class Category(
    val name: String,
    val values: List<String>,
    /** Optional "#RRGGBB" color per value. */
    val colors: Map<String, String> = emptyMap(),
    /** Optional file name in the pack's images/ folder per value, shown on its card. */
    val images: Map<String, String> = emptyMap(),
)

@Serializable
data class Technique(
    val title: String,
    /** File name inside the pack's videos/ folder. */
    val video: String,
    val description: String = "",
    /** When it was recorded, as YYYY-MM-DD. */
    val date: String = "",
    val instructor: String = "",
    val partner: String = "",
    /** Free-form tags, unlike [tags], which are choices from the school's categories. */
    val keywords: List<String> = emptyList(),
    /** Category name to the values that apply. */
    val tags: Map<String, List<String>> = emptyMap(),
    /** Videos of the techniques that can come next. Set in school.json only. */
    val followUps: List<String> = emptyList(),
) {
    /** Adds or removes a tag, keeping values in the category's order. */
    fun toggleTag(category: Category, value: String): Technique {
        val current = tags[category.name].orEmpty()
        val wanted = if (value in current) current - value else current + value
        val ordered = category.values.filter { it in wanted }
        return copy(tags = if (ordered.isEmpty()) tags - category.name else tags + (category.name to ordered))
    }
}
