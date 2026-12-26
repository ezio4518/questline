package io.github.ezio4518.questline.core.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Supabase cuts an answer off after so many rows, and doesn't say so. */
internal const val PAGE = 1000

/** The functions and tables of `supabase/migrations`, for the user [userId]. */
class SupabaseSyncClient(
    private val supabase: Supabase,
    private val account: Account,
    private val userId: String
) : SyncClient {
    override suspend fun pull(after: Long): Pull {
        // A row that changes between two pages is in both. The later one counts.
        val rows = linkedMapOf<RowKey, Row>()
        var from = after
        do {
            val page = page(from)
            val isLast = page.size < PAGE
            // The page can end in the middle of a push. A push is smaller than a page, so there is
            // always something before it.
            val whole = if (isLast) page else page.filter { it.revision < page.last().revision }
            if (!isLast && whole.isEmpty()) throw SyncException(SyncProblem.OTHER)
            whole.forEach { rows[RowKey(it.kind, it.id)] = it }
            from = whole.lastOrNull()?.revision ?: from
        } while (!isLast)
        return Pull(
            rows = rows.map { (key, row) -> SyncRow(key, row.body) },
            revision = if (rows.isEmpty()) head() else from
        )
    }

    private suspend fun page(after: Long): List<Row> = get(
        "sync_row?select=kind,id,revision,body&revision=gt.$after" +
            "&order=revision,kind,id&limit=$PAGE"
    )

    private suspend fun head(): Long =
        get<List<Head>>("sync_head?select=revision").firstOrNull()?.revision ?: 0

    override suspend fun push(known: Long, rows: List<SyncRow>): Long? {
        val body = buildJsonObject {
            put("known_revision", known)
            putJsonArray("changes") {
                rows.forEach {
                    addJsonObject {
                        put("kind", it.key.kind)
                        put("id", it.key.id)
                        put("body", it.body)
                    }
                }
            }
        }
        return account.call(userId) { supabase.post("rest/v1/rpc/sync_push", it, body) }.read()
    }

    private suspend inline fun <reified T> get(path: String): T =
        account.call(userId) { supabase.get("rest/v1/$path", it) }.read()
}

private inline fun <reified T> JsonElement.read(): T = try {
    Json.decodeFromJsonElement(this)
} catch (_: SerializationException) {
    // Its message quotes the answer, which has the user's tasks.
    throw SyncException(SyncProblem.OTHER)
}

@Serializable
private class Row(val kind: String, val id: String, val revision: Long, val body: JsonObject)

@Serializable
private class Head(val revision: Long)
