package com.scttech.android.kotlin.openmartialarts.model

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.Serializable

/** The contents of school.json. */
@Serializable
data class School(
    val schoolName: String,
    val applicationId: String? = null,
    /** Read by the build. They're here so that the app accepts them in school.json. */
    val versionCode: Int = 1,
    val versionName: String = "1.0",
    val iconBackgroundColor: String? = null,
    val primaryColor: String = "#1E3A5F",
    /** For selected chips and tabs. Without one they're tinted with the primary color. */
    val secondaryColor: String? = null,
    val backgroundColor: String? = null,
    /** A solid color for the top bar. Without one it matches the page. */
    val barColor: String? = null,
    /** Behind the logo in the top bar. */
    val logoBackground: String = "#FFFFFF",
    /** One of [LogoShape]. */
    val logoShape: String = LogoShape.CIRCLE,
    /** What to use in dark mode in place of the colors above. */
    val darkColors: DarkColors = DarkColors(),
    /** "system" follows the phone; "light" or "dark" holds the app to one. */
    val appearance: String = Appearance.SYSTEM,
    val categories: List<Category> = emptyList(),
    /** Name of the category whose values become the cards on the Browse tab. */
    val browseBy: String? = null,
    /** True when each technique's angles were filmed at once, so their timings match. */
    val syncedAngles: Boolean = false,
    val techniques: List<Technique> = emptyList(),
    /** Rank tests, in the order to show them. Without any, the app has no Tests tab. */
    val tests: List<RankTest> = emptyList(),
    /** Class plans. Without any, the app has no Classes tab. */
    val classes: List<ClassPlan> = emptyList(),
    /** Where the school teaches, and when. Without any, the app has no Locations tab. */
    val locations: List<Location> = emptyList(),
    val instructors: List<Instructor> = emptyList(),
    val about: About = About(),
    /** Starred videos. Only exported files have these four; they're read by importing. */
    val favorites: List<String> = emptyList(),
    /** Video file name to its repeat section. */
    val repeatSections: Map<String, ExportedSection> = emptyMap(),
    /** Videos checked off as learned. */
    val learned: List<String> = emptyList(),
    /** Video file name to the person's own notes on it. */
    val notes: Map<String, String> = emptyMap(),
)

/** What the About screen says about the school. */
@Serializable
data class About(
    val description: String = "",
    /** A web address, such as https://myschool.example. */
    val website: String = "",
    val email: String = "",
    val phone: String = "",
    val social: List<SocialLink> = emptyList(),
) {
    /** The web addresses, which have to be checked as they're opened on tap. */
    val addresses: List<String> get() = listOf(website).filter { it.isNotEmpty() } + social.map { it.url }
}

@Serializable
data class SocialLink(val name: String, val url: String)

/** Whether [technique]'s angles share a timeline: its own setting, else the school's. */
fun School.anglesSynced(technique: Technique): Boolean = technique.syncedAngles ?: syncedAngles

@Serializable
data class DarkColors(
    val primaryColor: String? = null,
    val secondaryColor: String? = null,
    val backgroundColor: String? = null,
    val barColor: String? = null,
)

/** The values [School.appearance] can take. */
object Appearance {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
    val ALL = listOf(SYSTEM, LIGHT, DARK)
}

/** The values [School.logoShape] can take; [NONE] draws no backing at all. */
object LogoShape {
    const val CIRCLE = "circle"
    const val ROUNDED = "rounded"
    const val SQUARE = "square"
    const val NONE = "none"
    val ALL = listOf(CIRCLE, ROUNDED, SQUARE, NONE)
}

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

/** Another view of a technique. Its video isn't listed as a technique of its own. */
@Serializable
data class Angle(
    /** File name inside the pack's videos/ folder. */
    val video: String,
    /** What sets this view apart, such as "Overhead". */
    val name: String = "",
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
    /** Other videos of this same technique. Null, unlike empty, means an edit leaves the school's alone. */
    val angles: List<Angle>? = null,
    /** Overrides [School.syncedAngles] for this technique. Set in school.json only. */
    val syncedAngles: Boolean? = null,
) {
    val otherAngles: List<Angle> get() = angles.orEmpty()

    /** The main video, then one per angle. */
    val videos: List<String> get() = listOf(video) + otherAngles.map { it.video }

    /** Adds or removes a tag, keeping values in the category's order. */
    fun toggleTag(category: Category, value: String): Technique {
        val current = tags[category.name].orEmpty()
        val wanted = if (value in current) current - value else current + value
        val ordered = category.values.filter { it in wanted }
        return copy(tags = if (ordered.isEmpty()) tags - category.name else tags + (category.name to ordered))
    }
}
