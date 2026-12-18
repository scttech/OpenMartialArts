package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.browseCategory
import com.scttech.android.kotlin.openmartialarts.model.browseGroups
import com.scttech.android.kotlin.openmartialarts.model.nextUncategorized
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseTest {
    private val position = Category("Position", listOf("Mount", "Back", "Half Guard"), images = mapOf("Back" to "back.jpg"))
    private val belt = Category("Belt", listOf("White"))

    private fun technique(video: String, vararg positions: String) = Technique(
        title = video,
        video = video,
        tags = if (positions.isEmpty()) emptyMap() else mapOf("Position" to positions.toList()),
    )

    @Test
    fun groupsFollowCategoryOrderWithUncategorizedLast() {
        val techniques = listOf(technique("a"), technique("b", "Back", "Mount"), technique("c", "Back"))

        val groups = browseGroups(position, techniques)

        assertEquals(listOf("Mount", "Back", null), groups.map { it.value })
        assertEquals(listOf("b", "c"), groups[1].techniques.map { it.video })
        assertEquals("back.jpg", groups[1].image)
    }

    @Test
    fun noUncategorizedGroupWhenEverythingHasAValue() {
        assertEquals(listOf("Mount"), browseGroups(position, listOf(technique("a", "Mount"))).map { it.value })
    }

    @Test
    fun browsesByTheNamedCategoryElsePositionElseTheFirst() {
        val both = listOf(belt, position)

        assertEquals(position, School("s", categories = both).browseCategory)
        assertEquals(belt, School("s", categories = both, browseBy = "Belt").browseCategory)
        assertEquals(belt, School("s", categories = listOf(belt)).browseCategory)
    }

    @Test
    fun nextUncategorizedSkipsTaggedOnesAndWrapsAround() {
        val techniques = listOf(technique("a"), technique("b", "Back"), technique("c"))

        assertEquals("c", nextUncategorized(position, techniques, "a")?.video)
        assertEquals("a", nextUncategorized(position, techniques, "c")?.video)
    }

    @Test
    fun noNextWhenOnlyTheCurrentOneIsUncategorized() {
        val techniques = listOf(technique("a"), technique("b", "Back"))

        assertNull(nextUncategorized(position, techniques, "a"))
    }

    @Test
    fun favoritesComeFirst() {
        val techniques = listOf(technique("a", "Mount"), technique("b"))

        val first = browseGroups(position, techniques, setOf("b")).first()

        assertTrue(first.isFavorites)
        assertEquals(listOf("b"), first.techniques.map { it.video })
    }
}
