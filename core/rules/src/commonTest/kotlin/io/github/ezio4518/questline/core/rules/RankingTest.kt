package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Rank
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RankingTest {
    private fun between(above: String?, below: String?) =
        rankBetween(above?.let(::Rank), below?.let(::Rank)).value

    @Test
    fun findsAShortRankInBetween() {
        val cases = mapOf(
            (null to null) to "i",
            ("i" to null) to "r",
            (null to "i") to "9",
            ("a" to "c") to "b",
            ("a" to "b") to "ai",
            ("a" to "a1") to "a0i",
            (null to "1") to "0i",
            (null to "01") to "00i",
            ("z" to null) to "zi",
            ("a" to "b5") to "b"
        )
        for ((ends, rank) in cases) {
            assertEquals(rank, between(ends.first, ends.second), "between $ends")
        }
    }

    @Test
    fun thereIsNoRoomInAnEmptyGap() {
        assertFailsWith<IllegalArgumentException> { between("a", "a") }
        assertFailsWith<IllegalArgumentException> { between("b", "a") }
    }

    @Test
    fun aThousandDragsStayInOrder() {
        val random = Random(seed = 1)
        val ranks = mutableListOf<Rank>()
        repeat(1000) {
            val index = random.nextInt(ranks.size + 1)
            ranks.add(index, rankBetween(ranks.getOrNull(index - 1), ranks.getOrNull(index)))
        }

        assertEquals(ranks.sorted(), ranks)
        assertEquals(1000, ranks.distinct().size)
    }

    @Test
    fun fiveHundredPushesToTheTopStayShort() {
        var top = rankBetween(null, null)
        repeat(500) { top = rankBetween(null, top) }

        assertTrue(top.value.length <= 130, "length ${top.value.length}")
    }
}
