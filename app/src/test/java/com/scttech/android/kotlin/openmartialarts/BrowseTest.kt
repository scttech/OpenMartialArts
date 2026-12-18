package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.model.Category
import com.scttech.android.kotlin.openmartialarts.model.GroupKind
import com.scttech.android.kotlin.openmartialarts.model.School
import com.scttech.android.kotlin.openmartialarts.model.Technique
import com.scttech.android.kotlin.openmartialarts.model.browseCategory
import com.scttech.android.kotlin.openmartialarts.model.browseGroups
import com.scttech.android.kotlin.openmartialarts.model.nextUncategorized
import com.scttech.android.kotlin.openmartialarts.model.stepFrames
import com.scttech.android.kotlin.openmartialarts.model.watched
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

        assertEquals(GroupKind.Favorites, first.kind)
        assertEquals(listOf("b"), first.techniques.map { it.video })
    }

    @Test
    fun recentlyWatchedKeepsItsOwnOrder() {
        val techniques = listOf(technique("a"), technique("b"))

        val group = browseGroups(position, techniques, recent = listOf("b", "gone", "a")).first()

        assertEquals(GroupKind.Recent, group.kind)
        assertEquals(listOf("b", "a"), group.techniques.map { it.video })
    }

    @Test
    fun watchingMovesAVideoToTheFrontAndTheListStaysShort() {
        assertEquals(listOf("b", "a", "c"), listOf("a", "b", "c").watched("b"))
        assertEquals(20, List(30) { "$it" }.watched("new").size)
    }

    @Test
    fun frameStepsDoNotDrift() {
        val length = 60.seconds
        var position = Duration.ZERO
        repeat(300) { position = stepFrames(position, length, 30f, 1) }

        assertEquals(10.seconds, position)
        assertEquals(Duration.ZERO, stepFrames(Duration.ZERO, length, 30f, -1))
    }
}
