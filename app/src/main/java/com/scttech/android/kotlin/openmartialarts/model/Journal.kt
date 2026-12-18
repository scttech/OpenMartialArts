package com.scttech.android.kotlin.openmartialarts.model

/** How many techniques "Recently watched" remembers. */
private const val RECENT_LIMIT = 20

/** This list of recently watched videos, newest first, after watching [video]. */
fun List<String>.watched(video: String): List<String> = (listOf(video) + (this - video)).take(RECENT_LIMIT)
