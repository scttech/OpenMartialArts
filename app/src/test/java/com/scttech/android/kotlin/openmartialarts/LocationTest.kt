package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.data.ParseResult
import com.scttech.android.kotlin.openmartialarts.data.parseSchool
import com.scttech.android.kotlin.openmartialarts.model.ClassTime
import com.scttech.android.kotlin.openmartialarts.model.Location
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class LocationTest {
    private val location = Location(
        "Main",
        schedule = listOf(
            ClassTime("Wednesday", "18:00", "19:00", "Adults"),
            ClassTime("monday", "18:00", "19:00", "Adults"),
            ClassTime("Monday", "9:00", "10:00", "Kids"),
            ClassTime("Monday", "17:00", "17:45", "Kids"),
        ),
    )

    @Test
    fun weekRunsFromMondayEarliestFirst() {
        val week = location.week()

        assertEquals(listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), week.keys.toList())
        assertEquals(listOf("9:00", "17:00", "18:00"), week.getValue(DayOfWeek.MONDAY).map { it.start })
    }

    @Test
    fun filtersByProgram() {
        assertEquals(listOf("Adults", "Kids"), location.programs)
        assertEquals(setOf(DayOfWeek.MONDAY), location.week("Kids").keys)
    }

    @Test
    fun reportsScheduleMistakes() {
        val json = """
            {"schoolName": "A", "locations": [
               {"name": "Main", "schedule": [
                  {"day": "Mon", "start": "18:00", "end": "19:00"},
                  {"day": "Monday", "start": "6pm", "end": "19:00"},
                  {"day": "Monday", "start": "19:00", "end": "18:00"}]},
               {"name": "Main"}]}
        """

        val result = parseSchool(json) as ParseResult.Invalid

        assertEquals(
            listOf(R.string.problem_duplicate_location) + List(3) { R.string.problem_class_time },
            result.problems.map { it.messageId },
        )
    }

    @Test
    fun nextClassIsTodayUntilItStartsThenNextWeek() {
        val monday = ClassTime("Monday", "18:00", "19:00")
        val date = LocalDate.of(2026, 12, 14)

        assertEquals(date.atTime(18, 0), monday.nextAfter(date.atTime(9, 0))?.start)
        assertEquals(date.plusWeeks(1).atTime(18, 0), monday.nextAfter(date.atTime(18, 0))?.start)
        assertEquals(date.atTime(19, 0), monday.nextAfter(date.minusDays(3).atTime(12, 0))?.endInclusive)
    }

    @Test
    fun weekCanStartToday() {
        assertEquals(
            listOf(DayOfWeek.WEDNESDAY, DayOfWeek.MONDAY),
            location.week(first = DayOfWeek.TUESDAY).keys.toList(),
        )
    }
}
