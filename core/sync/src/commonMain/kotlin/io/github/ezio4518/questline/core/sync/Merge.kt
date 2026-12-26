package io.github.ezio4518.questline.core.sync

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A group that only one side changed since [base] comes from that side. Without a [base], every
 * difference counts as changed by both.
 */
fun merge(base: JsonObject?, mine: JsonObject, theirs: JsonObject, rules: MergeRules): JsonObject {
    fun JsonObject.changed(group: Set<String>) =
        group.any { it in this && this[it] != base?.get(it) }

    val merged = mutableMapOf<String, JsonElement>()
    for (group in rules.groups(mine.keys + theirs.keys)) {
        val takeMine = when {
            !mine.changed(group) -> false
            !theirs.changed(group) -> true
            else -> rules.mineWins(group, mine, theirs)
        }
        val (first, second) = if (takeMine) mine to theirs else theirs to mine
        // A field that one side doesn't know is from another version of the app. It has to survive.
        group.forEach { field -> (first[field] ?: second[field])?.let { merged[field] = it } }
    }
    return JsonObject(merged)
}
