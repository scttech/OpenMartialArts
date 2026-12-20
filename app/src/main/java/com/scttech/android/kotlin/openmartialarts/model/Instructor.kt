package com.scttech.android.kotlin.openmartialarts.model

import kotlinx.serialization.Serializable

/** Someone who teaches at the school. */
@Serializable
data class Instructor(
    val name: String,
    /** Belt or title, as the school words it. */
    val rank: String = "",
    val bio: String = "",
    /** File name of a short introduction: in the pack's videos/ folder, or recorded on this device. */
    val video: String = "",
    /** Set by the app, so that renaming someone doesn't make them a second person. */
    val id: String = "",
    /** Marks someone deleted in the app, who may still be listed in school.json. */
    val removed: Boolean = false,
) {
    val key: String get() = id.ifEmpty { name }
}
