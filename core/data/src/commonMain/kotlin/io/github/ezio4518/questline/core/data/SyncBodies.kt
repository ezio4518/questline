package io.github.ezio4518.questline.core.data

import io.github.ezio4518.questline.core.sync.SyncException
import io.github.ezio4518.questline.core.sync.SyncProblem
import io.github.ezio4518.questline.core.sync.merge
import kotlinx.serialization.json.JsonObject

/**
 * Merges what another phone made of a row into [mine] and saves it.
 *
 * @return what the row is now.
 */
internal suspend fun SyncedTable<*>.save(
    base: JsonObject?,
    mine: JsonObject?,
    theirs: JsonObject
): JsonObject {
    // Read on its own first, so that a merge which makes no sense can fall back to it.
    val savesTheirs = readable { saving(theirs) } ?: appIsTooOld()
    val merged = if (mine == null) theirs else merge(base, mine, theirs, rules)
    val savesMerged = readable { saving(merged) }
    if (merged != mine) (savesMerged ?: savesTheirs)()
    return if (savesMerged == null) theirs else merged
}

/** The other phone moved this task, and its push history says so already. */
internal fun JsonObject.isMovedBy(theirs: JsonObject, base: JsonObject?): Boolean =
    PLACE.any { theirs[it] != base?.get(it) } && PLACE.all { this[it] == theirs[it] }

/** Keeps the fields that only a newer version of the app knows. */
internal fun JsonObject.over(base: JsonObject?) = JsonObject(base.orEmpty() + this)

internal fun appIsTooOld(): Nothing = throw SyncException(SyncProblem.APP_TOO_OLD)

// Every wrong value in a row ends in one of the two: a missing field, a number out of range, a date
// that is none.
private fun <T> readable(read: () -> T): T? = try {
    read()
} catch (_: IllegalArgumentException) {
    null
} catch (_: IllegalStateException) {
    null
}
