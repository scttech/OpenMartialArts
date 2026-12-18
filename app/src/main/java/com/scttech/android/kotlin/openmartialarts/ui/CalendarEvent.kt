package com.scttech.android.kotlin.openmartialarts.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Opens the calendar app with a new event filled in. The person saves it there, so no permission is
 * needed. False if the phone has no calendar app.
 */
fun Context.addToCalendar(title: String, place: String, time: ClosedRange<LocalDateTime>): Boolean {
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, title)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, place)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, time.start.toEpochMillis())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, time.endInclusive.toEpochMillis())
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun LocalDateTime.toEpochMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
