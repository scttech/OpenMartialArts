package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.data.ParseResult
import com.scttech.android.kotlin.openmartialarts.data.buildLibrary
import com.scttech.android.kotlin.openmartialarts.data.parseSchool
import com.scttech.android.kotlin.openmartialarts.data.withEdits
import com.scttech.android.kotlin.openmartialarts.model.ClassPlan
import com.scttech.android.kotlin.openmartialarts.data.linkProblems
import com.scttech.android.kotlin.openmartialarts.model.RankTest
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.TechniqueFilter
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolTest {
    private val armbar = Technique(
        title = "Armbar",
        video = "armbar.mp4",
        tags = mapOf("Position" to listOf("Mount"), "Type" to listOf("Submission")),
    )

    @Test
    fun examplePackIsValid() {
        val result = parseSchool(File("../school-example/school.json").readText())
        assertTrue(result.toString(), result is ParseResult.Valid)
    }

    @Test
    fun reportsEachMistake() {
        val json = """
            {"schoolName": "A", "primaryColor": "blue",
             "categories": [{"name": "Position", "values": ["Mount"]}],
             "techniques": [
               {"title": "X", "video": "x.mp4", "tags": {"Position": ["Mont"]}},
               {"title": "Y", "video": "x.mp4", "tags": {"Belt": ["White"]}}]}
        """
        val result = parseSchool(json) as ParseResult.Invalid
        assertEquals(
            listOf(
                R.string.problem_color,
                R.string.problem_duplicate_video,
                R.string.problem_unknown_value,
                R.string.problem_unknown_category,
            ),
            result.problems.map { it.messageId },
        )
    }

    @Test
    fun rejectsMisspelledSettings() {
        val result = parseSchool("""{"schoolName": "A", "primaryColour": "#000000"}""")
        assertTrue(result is ParseResult.Invalid)
    }

    @Test
    fun filterNeedsEveryCategoryButAnyValue() {
        val filter = TechniqueFilter().toggle("Position", "Guard").toggle("Position", "Mount")
        assertTrue(filter.matches(armbar))
        assertFalse(filter.toggle("Type", "Sweep").matches(armbar))
    }

    @Test
    fun searchMatchesTitleAndTags() {
        assertTrue(TechniqueFilter(query = "arm mount").matches(armbar))
        assertFalse(TechniqueFilter(query = "kimura").matches(armbar))
    }

    @Test
    fun togglingTwiceClears() {
        assertFalse(TechniqueFilter().toggle("Type", "Sweep").toggle("Type", "Sweep").isActive)
    }

    @Test
    fun unlistedVideosAreAdded() {
        val school = School(schoolName = "A", techniques = listOf(armbar))
        val library = buildLibrary(school, listOf("armbar.mp4", "knee_cut-pass.MOV", "notes.txt"))
        assertEquals(listOf("Armbar", "Knee cut pass"), library.techniques.map { it.title })
        assertEquals(setOf("armbar.mp4", "knee_cut-pass.MOV"), library.availableVideos)
    }

    @Test
    fun testsListTheirTechniquesInTheirOwnOrder() {
        val test = RankTest("Blue", listOf("b.mp4", "armbar.mp4"))
        val school = School(schoolName = "A", techniques = listOf(armbar), tests = listOf(test))
        val library = buildLibrary(school, listOf("b.mp4"))

        assertEquals(listOf("b.mp4", "armbar.mp4"), library.techniquesFor(test).map { it.video })
        assertTrue(linkProblems(library).isEmpty())
    }

    @Test
    fun reportsTestMistakes() {
        val json = """
            {"schoolName": "A", "tests": [
               {"name": "Blue", "videos": ["typo.mp4"]},
               {"name": "Blue", "videos": []}]}
        """
        val parsed = parseSchool(json) as ParseResult.Invalid
        assertEquals(listOf(R.string.problem_duplicate_test), parsed.problems.map { it.messageId })

        val school = School(schoolName = "A", tests = listOf(RankTest("Blue", listOf("typo.mp4"))))
        val problems = linkProblems(buildLibrary(school, emptyList()))
        assertEquals(listOf(R.string.problem_link_video), problems.map { it.messageId })
    }

    @Test
    fun followUpsLinkBothWaysAndSurviveEdits() {
        val sweep = Technique("Sweep", "sweep.mp4", followUps = listOf("armbar.mp4"))
        val school = School(schoolName = "A", techniques = listOf(sweep, armbar.copy(tags = emptyMap())))
        val library = buildLibrary(school, emptyList()).withEdits(listOf(Technique("Renamed", "sweep.mp4")))
        val (first, second) = library.techniques

        assertEquals(listOf("armbar.mp4"), library.followUps(first).map { it.video })
        assertEquals(listOf("Renamed"), library.leadingTo(second).map { it.title })
    }

    @Test
    fun classesListNewestFirst() {
        val classes = listOf(
            ClassPlan("Open mat", emptyList()),
            ClassPlan("Old", emptyList(), date = "2026-01-05"),
            ClassPlan("New", emptyList(), date = "2026-02-02"),
        )
        val library = buildLibrary(School(schoolName = "A", classes = classes), emptyList())

        assertEquals(listOf("New", "Old", "Open mat"), library.classPlans.map { it.name })
    }

    @Test
    fun reportsClassAndFollowUpMistakes() {
        val json = """
            {"schoolName": "A", "classes": [
               {"name": "Monday", "date": "Monday", "videos": []},
               {"name": "Monday", "videos": []}]}
        """
        val parsed = parseSchool(json) as ParseResult.Invalid
        assertEquals(
            listOf(R.string.problem_duplicate_class, R.string.problem_date),
            parsed.problems.map { it.messageId },
        )

        val technique = Technique("X", "x.mp4", followUps = listOf("typo.mp4"))
        val school = School(schoolName = "A", techniques = listOf(technique))
        val problems = linkProblems(buildLibrary(school, emptyList()))
        assertEquals(listOf(R.string.problem_link_video), problems.map { it.messageId })
    }
}
