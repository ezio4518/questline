package io.github.ezio4518.questline.core.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class MergeTest {
    private val rules = MergeRules(
        together = listOf(setOf("status", "closedAt")),
        mineWins = { _, mine, theirs -> mine.time > theirs.time }
    )

    private val JsonObject.time: Int
        get() = getValue("at").toString().toInt()

    private fun row(vararg fields: Pair<String, Any?>) = JsonObject(
        fields.associate { (name, value) ->
            name to if (value is Int) JsonPrimitive(value) else JsonPrimitive(value as String?)
        }
    )

    private val base = row(
        "title" to "Visa",
        "notes" to null,
        "status" to "OPEN",
        "closedAt" to null,
        "at" to 1
    )

    private fun JsonObject.with(vararg fields: Pair<String, Any?>) = JsonObject(this + row(*fields))

    @Test
    fun changesOfDifferentFieldsAreBothKept() {
        val mine = base.with("notes" to "Bring photos", "at" to 2)
        val theirs = base.with("status" to "DONE", "closedAt" to "noon", "at" to 3)

        assertEquals(
            base.with(
                "notes" to "Bring photos",
                "status" to "DONE",
                "closedAt" to "noon",
                "at" to 3
            ),
            merge(base, mine, theirs, rules)
        )
    }

    @Test
    fun theLaterChangeOfOneFieldWins() {
        val early = base.with("title" to "Early", "at" to 2)
        val late = base.with("title" to "Late", "at" to 3)

        assertEquals(late, merge(base, mine = early, theirs = late, rules))
        assertEquals(late, merge(base, mine = late, theirs = early, rules))
    }

    @Test
    fun fieldsThatBelongTogetherComeFromOneSide() {
        val dropped = base.with("status" to "DROPPED", "closedAt" to "10:00", "at" to 2)
        val done = base.with("status" to "DONE", "closedAt" to "11:00", "at" to 3)

        assertEquals(done, merge(base, mine = dropped, theirs = done, rules))
        assertEquals(done, merge(base, mine = done, theirs = dropped, rules))
    }

    @Test
    fun aFieldThatOneSideDoesNotKnowSurvives() {
        val fromNewApp = base.with("color" to "red")

        assertEquals(fromNewApp, merge(base, mine = base, theirs = fromNewApp, rules))
        assertEquals(
            fromNewApp.with("title" to "New", "at" to 2),
            merge(fromNewApp, fromNewApp, base.with("title" to "New", "at" to 2), rules)
        )
    }

    @Test
    fun withoutABaseTheLaterRowWins() {
        val mine = base.with("title" to "Mine", "at" to 2)
        val theirs = base.with("title" to "Theirs", "at" to 3)

        assertEquals(theirs, merge(null, mine, theirs, rules))
        assertEquals(theirs, merge(null, theirs, mine, rules))
    }
}
