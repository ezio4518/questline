package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Rank
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.Tier
import kotlinx.datetime.LocalDate

/** A rank that sorts after [above] and before [below]. Null means the end of the list. */
fun rankBetween(above: Rank?, below: Rank?): Rank {
    require(above == null || below == null || above < below) { "No rank fits between these two" }
    return Rank(textBetween(above?.value.orEmpty(), below?.value))
}

/** Reads both texts as fractions, so "a" is 0.a, and finds a short one in between. */
private fun textBetween(above: String, below: String?): String {
    val shared = below?.indices?.firstOrNull { above.getOrElse(it) { FIRST } != below[it] } ?: 0
    if (below != null && shared > 0) {
        return below.take(shared) + textBetween(above.drop(shared), below.drop(shared))
    }
    val low = above.firstOrNull()?.let(Rank.ALPHABET::indexOf) ?: 0
    val high = below?.firstOrNull()?.let(Rank.ALPHABET::indexOf) ?: Rank.ALPHABET.length
    return when {
        high - low > 1 -> Rank.ALPHABET[(low + high) / 2].toString()
        below != null && below.length > 1 -> below.take(1)
        else -> Rank.ALPHABET[low] + textBetween(above.drop(1), null)
    }
}

private val FIRST = Rank.ALPHABET.first()

/** Moves these tasks above everything planned for [date] in their tiers, and keeps their order. */
internal fun List<Task>.placedOnTop(date: LocalDate, state: State): List<Task> =
    groupBy { it.tier }.flatMap { (tier, moved) ->
        var below = state.ranks(date, tier, except = moved).minOrNull()
        moved.asReversed().map { task ->
            val rank = rankBetween(null, below)
            below = rank
            task.copy(plannedDate = date, rank = rank)
        }.asReversed()
    }

/** Moves these tasks below everything planned for [date] in their tiers, and keeps their order. */
internal fun List<Task>.placedAtBottom(date: LocalDate, state: State): List<Task> =
    groupBy { it.tier }.flatMap { (tier, moved) ->
        var above = state.ranks(date, tier, except = moved).maxOrNull()
        moved.map { task ->
            val rank = rankBetween(above, null)
            above = rank
            task.copy(plannedDate = date, rank = rank)
        }
    }

internal fun State.ranks(date: LocalDate?, tier: Tier, except: List<Task>): List<Rank> {
    val moved = except.map { it.id }.toSet()
    return tasks.filter { it.plannedDate == date && it.tier == tier && it.id !in moved }
        .map { it.rank }
}
