package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.data.ParseResult
import com.scttech.android.kotlin.openmartialarts.data.buildLibrary
import com.scttech.android.kotlin.openmartialarts.data.exportSchool
import com.scttech.android.kotlin.openmartialarts.data.parseImport
import com.scttech.android.kotlin.openmartialarts.data.withInstructors
import com.scttech.android.kotlin.openmartialarts.model.Instructor
import com.scttech.android.kotlin.openmartialarts.model.School
import org.junit.Assert.assertEquals
import org.junit.Test

class InstructorsTest {
    private val sam = Instructor("Sam", video = "intro.mp4")
    private val library = buildLibrary(School("A", instructors = listOf(sam)), listOf("a.mp4", "intro.mp4"))

    private fun names(edits: List<Instructor>) = library.withInstructors(edits).school.instructors.map { it.name }

    @Test
    fun introductionsAreNotTechniques() {
        assertEquals(listOf("a.mp4"), library.techniques.map { it.video })
        val removed = library.withInstructors(listOf(sam.copy(removed = true)))
        assertEquals(listOf("a.mp4"), removed.techniques.map { it.video })
    }

    @Test
    fun editsRenameAddAndRemove() {
        val renamed = sam.copy(name = "Samantha", id = "Sam")
        assertEquals(listOf("Samantha", "Alex"), names(listOf(renamed, Instructor("Alex", id = "1"))))
        assertEquals(emptyList<String>(), names(listOf(sam.copy(removed = true))))
    }

    @Test
    fun exportCarriesInstructors() {
        val edited = library.withInstructors(listOf(Instructor("Sam", rank = "Black belt", id = "2")))
        val result = parseImport(exportSchool(edited), library) as ParseResult.Valid
        assertEquals(edited.school.instructors, result.school.instructors)
    }
}
