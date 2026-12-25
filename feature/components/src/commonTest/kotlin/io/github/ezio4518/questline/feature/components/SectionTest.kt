package io.github.ezio4518.questline.feature.components

import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SectionTest {
    private val start = listOf(
        section(Tier.MAIN, "a", "b"),
        section(Tier.SIDE, "c"),
        section(Tier.BONUS)
    )

    private fun section(tier: Tier, vararg ids: String) =
        Section(tier, ids.map { TaskRowState(TaskId(it), it, tier) })

    /** `ab|c|` is a and b in the first section, c in the second one and nothing in the third. */
    private fun List<Section<Tier>>.text() =
        joinToString("|") { section -> section.tasks.joinToString("") { it.title } }

    @Test
    fun aTaskTakesThePlaceOfWhatItIsDraggedOver() {
        val table = listOf(
            Triple("a", "b", "ba|c|"),
            Triple("b", "a", "ba|c|"),
            Triple("b", "SIDE", "a|bc|"),
            Triple("c", "SIDE", "abc||"),
            Triple("c", "BONUS", "ab||c"),
            Triple("a", "BONUS", "b|c|a"),
            Triple("c", "a", "cab||"),
            // Not above the first heading, and nothing for keys from elsewhere.
            Triple("a", "MAIN", "ab|c|"),
            Triple("a", "header", "ab|c|"),
            Triple("x", "b", "ab|c|")
        )
        for ((from, to, expected) in table) {
            assertEquals(expected, start.moved(from, to).text(), "$from to $to")
        }
    }

    @Test
    fun aSpotIsTheSectionAndTheTaskAbove() {
        assertEquals(Spot(Tier.MAIN, below = null), start.spotOf("a"))
        assertEquals(Spot(Tier.MAIN, start.first().tasks.first()), start.spotOf("b"))
        assertNull(start.spotOf("x"))
    }

    @Test
    fun talkBackStepsLandBetweenTheRightTasks() {
        val tasks = section(Tier.SIDE, "a", "b", "c").tasks
        val belows = tasks.indices.map { index ->
            movesInside(Tier.SIDE, tasks, index).map { it.step to it.below?.value }
        }
        assertEquals(
            listOf(
                listOf(Direction.DOWN to "b"),
                listOf(Direction.UP to null, Direction.DOWN to "c"),
                listOf(Direction.UP to "a")
            ),
            belows
        )
    }
}
