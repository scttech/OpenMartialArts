package com.scttech.android.kotlin.openmartialarts.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** A stored YYYY-MM-DD date in the reader's own format. */
fun formatDate(date: String): String =
    LocalDate.parse(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
