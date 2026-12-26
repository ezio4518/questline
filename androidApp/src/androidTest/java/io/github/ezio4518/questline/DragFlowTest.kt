package io.github.ezio4518.questline

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.model.TaskStatus
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.rules.openIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext

/** A task that is held and dragged. */
class DragFlowTest {
    @get:Rule(order = 0)
    val data = SampleTasks()

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    @Before
    fun waitForTheTasks() = app.waitForText("Submit visa form")

    private fun row(title: String) = app.onNode(
        hasText(title) and SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)
    )

    private fun SemanticsNodeInteraction.middle() = fetchSemanticsNode().boundsInRoot.center.y

    private fun drag(title: String, to: SemanticsNodeInteraction) {
        // Cards above the tasks come and go with the time of the day. At the edge of the screen a
        // drag scrolls the list too, so the target goes to the middle first.
        val fromMiddle = to.middle() - app.onRoot().middle()
        app.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, fromMiddle)
        }
        app.waitForIdle()
        val way = to.middle() - row(title).middle()
        row(title).performTouchInput {
            down(center)
            advanceEventTime(HOLD_MS)
            repeat(STEPS) { moveBy(Offset(0f, way / STEPS), delayMillis = STEP_MS) }
            advanceEventTime(HOLD_MS)
            up()
        }
        app.waitForIdle()
    }

    private fun saved(tier: Tier) = runBlocking {
        val (state, now) = GlobalContext.get().get<Quests>().snapshots.first()
        state.tasks.openIn(tier, now.today).map { it.title }
    }

    @Test
    fun aTaskIsRankedAgainInsideItsTier() {
        drag("Gym", to = row("Submit visa form"))

        val order = listOf("Gym", "Submit visa form", "Plan the week")
        app.waitUntil(5_000) { saved(Tier.MAIN) == order }
        app.waitForIdle()
        assertEquals(order, order.sortedBy { row(it).middle() })
    }

    @Test
    fun aDragPastTheHeadingChangesTheTier() {
        drag("Gym", to = app.onNodeWithText("Side Quest"))

        app.waitUntil(5_000) { saved(Tier.SIDE) == listOf("Gym") }
        assertEquals(listOf("Submit visa form", "Plan the week"), saved(Tier.MAIN))
    }

    @Test
    fun aHoldWithoutADragChangesNothingAndOpensNothing() {
        row("Gym").performTouchInput {
            down(center)
            advanceEventTime(HOLD_MS)
            up()
        }
        app.waitForIdle()

        assertEquals(0, app.onAllNodesWithText("Planned for").fetchSemanticsNodes().size)
        assertEquals(listOf("Submit visa form", "Plan the week", "Gym"), saved(Tier.MAIN))
    }

    @Test
    fun inUpcomingADragPicksAnotherDay() {
        data.changeTo("Gym") { copy(plannedDate = plannedDate?.plus(1, DateTimeUnit.DAY)) }
        app.onNodeWithText("Upcoming").performClick()
        app.waitForText("Tomorrow")
        app.waitForText("Gym")

        drag("Gym", to = app.onAllNodesWithText("Free day")[0])

        val day = runBlocking {
            val (state, now) = GlobalContext.get().get<Quests>().snapshots.first { (state, now) ->
                state.tasks.any {
                    it.status == TaskStatus.Open &&
                        it.plannedDate == now.today.plus(2, DateTimeUnit.DAY)
                }
            }
            state.tasks.single { it.title == "Gym" }.plannedDate to now.today
        }
        assertEquals(day.second.plus(2, DateTimeUnit.DAY), day.first)
    }

    private companion object {
        const val HOLD_MS = 800L
        const val STEPS = 30
        const val STEP_MS = 16L
    }
}
