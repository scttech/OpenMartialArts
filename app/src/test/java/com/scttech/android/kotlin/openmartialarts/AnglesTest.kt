package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.data.ParseResult
import com.scttech.android.kotlin.openmartialarts.data.buildLibrary
import com.scttech.android.kotlin.openmartialarts.data.exportSchool
import com.scttech.android.kotlin.openmartialarts.data.linkProblems
import com.scttech.android.kotlin.openmartialarts.data.parseImport
import com.scttech.android.kotlin.openmartialarts.data.parseSchool
import com.scttech.android.kotlin.openmartialarts.data.withEdits
import com.scttech.android.kotlin.openmartialarts.model.Angle
import com.scttech.android.kotlin.openmartialarts.model.RankTest
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.anglesSynced
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnglesTest {
    private val sweep = Technique("Sweep", "a.mp4", angles = listOf(Angle("b.mp4", "Overhead")))
    private val test = RankTest("White", listOf("b.mp4", "a.mp4"))
    private val school = School(schoolName = "A", techniques = listOf(sweep), tests = listOf(test))
    private val library = buildLibrary(school, listOf("a.mp4", "b.mp4", "c.mp4"))

    private fun videos(techniques: List<Technique>) = techniques.map { it.video }

    @Test
    fun anglesAreNotTechniquesOfTheirOwn() {
        assertEquals(listOf("a.mp4", "c.mp4"), videos(library.techniques))
    }

    @Test
    fun linksToAnAngleLeadToItsTechnique() {
        assertEquals(listOf("a.mp4"), videos(library.techniquesFor(test)))
        assertEquals(emptyList<Any>(), linkProblems(library))
    }

    @Test
    fun anEditCanAddAndRemoveAngles() {
        val added = sweep.copy(angles = sweep.otherAngles + Angle("c.mp4"))
        assertEquals(listOf("a.mp4"), videos(library.withEdits(listOf(added)).techniques))

        val removed = sweep.copy(angles = emptyList())
        assertEquals(listOf("a.mp4", "b.mp4", "c.mp4"), videos(library.withEdits(listOf(removed)).techniques))
    }

    @Test
    fun anEditSayingNothingAboutAnglesKeepsTheSchools() {
        val renamed = Technique("Scissor", "a.mp4")
        assertEquals(sweep.angles, library.withEdits(listOf(renamed)).techniques.first().angles)
    }

    @Test
    fun aTechniquesSyncSettingWinsOverTheSchools() {
        assertFalse(school.anglesSynced(sweep))
        assertTrue(school.anglesSynced(sweep.copy(syncedAngles = true)))
        assertFalse(school.copy(syncedAngles = true).anglesSynced(sweep.copy(syncedAngles = false)))
    }

    @Test
    fun anEditKeepsTheSchoolsSyncSetting() {
        val synced = school.copy(techniques = listOf(sweep.copy(syncedAngles = true)))
        val edited = buildLibrary(synced, emptyList()).withEdits(listOf(Technique("Scissor", "a.mp4")))
        assertEquals(true, edited.techniques.first().syncedAngles)
    }

    @Test
    fun choicesLeaveOutVideosAlreadyInUse() {
        assertEquals(listOf("c.mp4"), videos(library.angleChoices(sweep)))
        assertEquals(listOf("b.mp4", "c.mp4"), videos(library.angleChoices(sweep.copy(angles = emptyList()))))
        // c.mp4 can't take a.mp4, which has angles, or b.mp4, which is one.
        assertEquals(emptyList<String>(), videos(library.angleChoices(Technique("C", "c.mp4"))))
    }

    @Test
    fun exportKeepsAngles() {
        val result = parseImport(exportSchool(library), library) as ParseResult.Valid
        assertEquals(library.techniques, result.school.techniques)
    }

    @Test
    fun aVideoListedTwiceIsReported() {
        val json = """{"schoolName": "A", "techniques": [
            {"title": "X", "video": "x.mp4", "angles": [{"video": "y.mp4"}]},
            {"title": "Y", "video": "y.mp4"}]}"""
        val result = parseSchool(json) as ParseResult.Invalid
        assertEquals(listOf(R.string.problem_duplicate_video), result.problems.map { it.messageId })
    }
}
