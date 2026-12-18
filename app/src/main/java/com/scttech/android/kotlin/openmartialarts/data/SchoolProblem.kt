package com.scttech.android.kotlin.openmartialarts.data

import androidx.annotation.StringRes

/** Something wrong in school.json, described well enough for the person editing it to fix. */
data class SchoolProblem(
    @param:StringRes val messageId: Int,
    val args: List<String> = emptyList(),
)
