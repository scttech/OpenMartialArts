package com.scttech.android.kotlin.openmartialarts

import androidx.compose.ui.graphics.Color
import com.scttech.android.kotlin.openmartialarts.data.ParseResult
import com.scttech.android.kotlin.openmartialarts.data.parseSchool
import com.scttech.android.kotlin.openmartialarts.model.DarkColors
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.ui.barColorFor
import com.scttech.android.kotlin.openmartialarts.ui.isDark
import com.scttech.android.kotlin.openmartialarts.ui.schoolColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    private val school = School("A", primaryColor = "#000080", backgroundColor = "#202020")

    @Test
    fun textSuitsTheBackground() {
        val colors = schoolColors(school, dark = false)
        assertEquals(Color(0xFF202020), colors.background)
        assertEquals(Color.White, colors.onBackground)
        assertEquals(Color(0xFF000080), colors.primary)
    }

    @Test
    fun darkModeUsesItsOwnColorsAndNotTheLightBackground() {
        val own = school.copy(darkColors = DarkColors(primaryColor = "#FFCC00"))
        val colors = schoolColors(own, dark = true)
        assertEquals(Color(0xFFFFCC00), colors.primary)
        assertNotEquals(Color(0xFF202020), colors.background)
    }

    @Test
    fun appearanceCanOverrideThePhone() {
        assertTrue(school.isDark(systemDark = true))
        assertFalse(school.copy(appearance = "light").isDark(systemDark = true))
        assertTrue(school.copy(appearance = "dark").isDark(systemDark = false))
    }

    @Test
    fun barColorCarriesIntoDarkModeUnlessReplaced() {
        val branded = school.copy(barColor = "#FF0000")
        assertEquals(Color.Red, branded.barColorFor(dark = true))
        val own = branded.copy(darkColors = DarkColors(barColor = "#0000FF"))
        assertEquals(Color.Blue, own.barColorFor(dark = true))
        assertEquals(Color.Red, own.barColorFor(dark = false))
        assertNull(school.barColorFor(dark = false))
    }

    @Test
    fun anUnknownLogoShapeIsReported() {
        val result = parseSchool("""{"schoolName": "A", "logoShape": "star"}""") as ParseResult.Invalid
        assertEquals(listOf(R.string.problem_logo_shape), result.problems.map { it.messageId })
    }

    @Test
    fun onlyWebAddressesCanBeLinkedFromAbout() {
        val json = """{"schoolName": "A", "about": {"website": "https://a.example",
            "social": [{"name": "X", "url": "intent:#Intent;end"}, {"name": "Y", "url": "javascript:alert(1)"}]}}"""
        val result = parseSchool(json) as ParseResult.Invalid
        assertEquals(List(2) { R.string.problem_address }, result.problems.map { it.messageId })
    }

    @Test
    fun badThemeSettingsAreReported() {
        val json = """{"schoolName": "A", "appearance": "dim", "darkColors": {"backgroundColor": "black"}}"""
        val result = parseSchool(json) as ParseResult.Invalid
        assertEquals(listOf(R.string.problem_color, R.string.problem_appearance), result.problems.map { it.messageId })
    }
}
