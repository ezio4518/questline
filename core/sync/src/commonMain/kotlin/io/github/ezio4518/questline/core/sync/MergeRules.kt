package io.github.ezio4518.questline.core.sync

import kotlinx.serialization.json.JsonObject

/**
 * How two versions of one row become one.
 *
 * @property together fields that only make sense as a group, such as a status and its time. A group
 * comes from one side as a whole.
 * @property mineWins decides when both sides changed the same group.
 */
class MergeRules(
    private val together: List<Set<String>> = emptyList(),
    val mineWins: (group: Set<String>, mine: JsonObject, theirs: JsonObject) -> Boolean =
        { _, _, _ -> false }
) {
    internal fun groups(fields: Set<String>): List<Set<String>> =
        together + (fields - together.flatten().toSet()).map(::setOf)
}
