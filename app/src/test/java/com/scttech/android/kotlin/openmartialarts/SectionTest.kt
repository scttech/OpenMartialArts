package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import com.scttech.android.kotlin.openmartialarts.model.Section
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SectionTest {
    private val section = Section(2.seconds, 5.seconds)

    @Test
    fun playsOnInsideTheSection() {
        assertNull(section.restartFrom(3.seconds))
        assertNull(section.restartFrom(2.seconds - 100.milliseconds))
    }

    @Test
    fun restartsOutsideTheSection() {
        assertEquals(2.seconds, section.restartFrom(5.seconds))
        assertEquals(2.seconds, section.restartFrom(0.seconds))
    }

    @Test
    fun savedSectionSurvivesStorage() {
        val saved = SavedSection(section, enabled = false)

        assertEquals(saved, SavedSection.decode(saved.encode()))
        assertNull(SavedSection.decode("nonsense"))
    }

    @Test
    fun savedSectionAppliesOnlyWhenOnAndWithinTheVideo() {
        assertEquals(section, SavedSection(section, enabled = true).activeIn(5.seconds))
        assertNull(SavedSection(section, enabled = true).activeIn(4.seconds))
        assertNull(SavedSection(section, enabled = false).activeIn(5.seconds))
    }
}
