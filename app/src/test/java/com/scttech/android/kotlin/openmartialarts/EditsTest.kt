package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.data.ParseResult
import com.scttech.android.kotlin.openmartialarts.data.PersonalData
import com.scttech.android.kotlin.openmartialarts.data.buildLibrary
import com.scttech.android.kotlin.openmartialarts.data.exportSchool
import com.scttech.android.kotlin.openmartialarts.data.parseImport
import com.scttech.android.kotlin.openmartialarts.data.parseSchool
import com.scttech.android.kotlin.openmartialarts.data.personalData
import com.scttech.android.kotlin.openmartialarts.data.replacedBy
import com.scttech.android.kotlin.openmartialarts.data.withEdits
import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Section
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.TechniqueFilter
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditsTest {
    private val position = Category("Position", listOf("Guard", "Mount"))
    private val library = buildLibrary(
        School(schoolName = "A", categories = listOf(position)),
        listOf("a.mp4", "b.mp4"),
    )
    private val edit = Technique(
        title = "Armbar",
        video = "a.mp4",
        description = "Hips up",
        date = "2026-03-31",
        instructor = "Sam",
        partner = "Alex",
        keywords = listOf("competition"),
        tags = mapOf("Position" to listOf("Mount")),
    )

    @Test
    fun editReplacesTheTechniqueForItsVideo() {
        assertEquals(listOf("Armbar", "B"), library.withEdits(listOf(edit)).techniques.map { it.title })
    }

    @Test
    fun laterEditsReplaceEarlierOnesAndKeepTheRest() {
        val other = Technique("Sweep", "b.mp4")
        val renamed = edit.copy(title = "Juji")
        assertEquals(listOf(other, renamed), listOf(edit, other).replacedBy(listOf(renamed)))
    }

    @Test
    fun removedTagValuesAreDropped() {
        val stale = edit.copy(tags = mapOf("Position" to listOf("Gone"), "Old" to listOf("X")))
        assertTrue(library.withEdits(listOf(stale)).techniques.first().tags.isEmpty())
    }

    @Test
    fun exportImportsBackUnchanged() {
        val edited = library.withEdits(listOf(edit))
        val result = parseImport(exportSchool(edited), library) as ParseResult.Valid
        assertEquals(edited.techniques, result.school.techniques)
    }

    @Test
    fun importRejectsTagsThisAppLacks() {
        val other = buildLibrary(School(schoolName = "B"), emptyList())
        val result = parseImport(exportSchool(library.withEdits(listOf(edit))), other)
        assertTrue(result is ParseResult.Invalid)
    }

    @Test
    fun searchCoversTheExtraFields() {
        listOf("sam", "alex", "competition", "2026-03").forEach {
            assertTrue(it, TechniqueFilter(query = it).matches(edit))
        }
    }

    @Test
    fun badDatesAreReported() {
        val json = """{"schoolName": "A", "techniques": [{"title": "X", "video": "x.mp4", "date": "3/31/26"}]}"""
        val result = parseSchool(json) as ParseResult.Invalid
        assertEquals(listOf(R.string.problem_date), result.problems.map { it.messageId })
    }

    @Test
    fun numberedVideosListInNumberOrder() {
        val numbered = buildLibrary(School(schoolName = "A"), listOf("10.mp4", "2.mp4", "1.mp4"))
        assertEquals(listOf("1", "2", "10"), numbered.techniques.map { it.title })
    }

    @Test
    fun filtersByInstructor() {
        val edited = library.withEdits(listOf(edit))
        assertEquals(listOf("Sam"), edited.instructors)
        val filter = TechniqueFilter().toggleInstructor("Sam")
        assertEquals(listOf("Armbar"), edited.techniques.filter(filter::matches).map { it.title })
        assertFalse(filter.toggleInstructor("Sam").isActive)
    }

    @Test
    fun tagsKeepTheCategoryOrder() {
        val tagged = edit.toggleTag(position, "Guard")
        assertEquals(listOf("Guard", "Mount"), tagged.tags["Position"])
        assertEquals(emptyMap<String, List<String>>(), edit.toggleTag(position, "Mount").tags)
    }

    @Test
    fun exportCarriesPersonalData() {
        val personal = PersonalData(
            favorites = setOf("b.mp4"),
            learned = setOf("a.mp4"),
            notes = mapOf("b.mp4" to "Keep the elbow in"),
            sections = mapOf("a.mp4" to SavedSection(Section(1.seconds, 3.seconds), enabled = false)),
        )

        val result = parseImport(exportSchool(library, personal), library) as ParseResult.Valid

        assertEquals(personal, result.school.personalData)
    }

    @Test
    fun badRepeatSectionsAreReported() {
        val json = """{"schoolName": "A", "repeatSections": {"a.mp4": {"startMillis": 900, "endMillis": 100}}}"""
        val result = parseSchool(json) as ParseResult.Invalid
        assertEquals(listOf(R.string.problem_section), result.problems.map { it.messageId })
    }
}
