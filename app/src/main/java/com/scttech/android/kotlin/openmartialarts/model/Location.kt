package com.scttech.android.kotlin.openmartialarts.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters
import kotlinx.serialization.Serializable

/** One or two digits for the hour, so both "9:00" and "09:00" work. */
private val timeFormat = DateTimeFormatter.ofPattern("H:mm")

@Serializable
data class Location(
    val name: String,
    val address: String = "",
    val phone: String = "",
    val schedule: List<ClassTime> = emptyList(),
) {
    /** Who classes are for, such as "Kids" and "Adults", in the order first listed. */
    val programs: List<String>
        get() = schedule.map { it.program }.filter { it.isNotEmpty() }.distinct()

    /** Classes by day, starting the week at [first], earliest first. A null [program] means everyone's. */
    fun week(program: String? = null, first: DayOfWeek = DayOfWeek.MONDAY): Map<DayOfWeek, List<ClassTime>> = schedule
        .filter { program == null || it.program == program }
        .mapNotNull { time -> time.dayOfWeek?.let { it to time } }
        .sortedWith(compareBy({ Math.floorMod(it.first.value - first.value, DayOfWeek.entries.size) }, { it.second.startTime }))
        .groupBy({ it.first }, { it.second })
}

/** A weekly class. */
@Serializable
data class ClassTime(
    /** In English, e.g. "Monday". */
    val day: String,
    /** 24-hour, e.g. "18:30". */
    val start: String,
    val end: String,
    /** Who it's for. */
    val program: String = "",
    /** What it is, e.g. "Fundamentals". */
    val name: String = "",
) {
    val dayOfWeek: DayOfWeek?
        get() = DayOfWeek.entries.find { it.name.equals(day, ignoreCase = true) }

    val startTime: LocalTime? get() = parseTime(start)

    val endTime: LocalTime? get() = parseTime(end)

    val isValid: Boolean
        get() {
            val from = startTime
            val to = endTime
            return dayOfWeek != null && from != null && to != null && to > from
        }

    /** When this class next begins after [now]; null if the day or times can't be read. */
    fun nextAfter(now: LocalDateTime): ClosedRange<LocalDateTime>? {
        val day = dayOfWeek ?: return null
        val from = startTime ?: return null
        val to = endTime ?: return null
        val thisWeek = now.toLocalDate().with(TemporalAdjusters.nextOrSame(day))
        val date = if (thisWeek.atTime(from) > now) thisWeek else thisWeek.plusWeeks(1)
        return date.atTime(from)..date.atTime(to)
    }
}

private fun parseTime(text: String): LocalTime? = try {
    LocalTime.parse(text, timeFormat)
} catch (_: DateTimeParseException) {
    null
}
