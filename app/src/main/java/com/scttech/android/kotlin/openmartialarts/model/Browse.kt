package com.scttech.android.kotlin.openmartialarts.model

import androidx.annotation.Keep

private const val DEFAULT_BROWSE_CATEGORY = "Position"

/** Kept by name, as it's passed between screens. */
@Keep
enum class GroupKind { Favorites, Recent, Category }

/**
 * One card on the Browse tab: the favorites, the recently watched, or the techniques with [value],
 * where a null [value] in a category holds the ones that have none.
 */
data class BrowseGroup(
    val value: String?,
    val techniques: List<Technique>,
    val image: String? = null,
    val kind: GroupKind = GroupKind.Category,
)

/** The category the cards are made from: the one the school names, else Position, else the first. */
val School.browseCategory: Category?
    get() = categories.find { it.name == (browseBy ?: DEFAULT_BROWSE_CATEGORY) } ?: categories.firstOrNull()

/** Favorites, recently watched, then a group per value in the category's order, then uncategorized. Empty ones are left out. */
fun browseGroups(
    category: Category?,
    techniques: List<Technique>,
    favorites: Set<String> = emptySet(),
    recent: List<String> = emptyList(),
): List<BrowseGroup> {
    val starred = BrowseGroup(null, techniques.filter { it.video in favorites }, kind = GroupKind.Favorites)
    val byVideo = techniques.associateBy { it.video }
    val watched = BrowseGroup(null, recent.mapNotNull { byVideo[it] }, kind = GroupKind.Recent)
    val values = category?.values.orEmpty()
    val groups = values.map { value ->
        val matching = techniques.filter { value in it.tags[category?.name].orEmpty() }
        BrowseGroup(value, matching, category?.images?.get(value))
    }
    val uncategorized = BrowseGroup(null, techniques.filter { it.tags[category?.name].isNullOrEmpty() })
    return (listOf(starred, watched) + groups + uncategorized).filter { it.techniques.isNotEmpty() }
}

/** The next technique after [video], wrapping around, that has no value in [category]. */
fun nextUncategorized(category: Category?, techniques: List<Technique>, video: String): Technique? {
    if (category == null) return null
    val after = techniques.indexOfFirst { it.video == video } + 1
    return (techniques.drop(after) + techniques.take(after))
        .firstOrNull { it.video != video && it.tags[category.name].isNullOrEmpty() }
}
