package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.Task

/**
 * What another app shared, as the start of a task.
 *
 * @property notes null when there is no more to know than the title.
 */
data class SharedText(val title: String, val notes: String?)

private val LINK = Regex("https?://\\S+")
private val SPACES = Regex("\\s+")

/**
 * A browser gives the title of the page as [subject] and the link as [text]. A chat gives only a
 * [text], with a link in it or without.
 *
 * @return null when there is nothing to make a task of.
 */
fun readShared(subject: String?, text: String?): SharedText? {
    val heading = subject.orEmpty().readable()
    val body = text.orEmpty().readable()
    val name = heading.firstWords() ?: body.replace(LINK, " ").firstWords() ?: body.site()
    return name?.let {
        val title = it.cutTo(Task.MAX_TITLE_LENGTH)
        val parts = if (title == name) listOf(body) else listOf(heading, body)
        val notes = parts.filter(String::isNotEmpty).joinToString("\n").cutTo(Task.MAX_NOTES_LENGTH)
        SharedText(title, notes.takeIf { all -> all.isNotEmpty() && all.squeezed() != title })
    }
}

/** The database of the server refuses some control characters, and the whole backup with them. */
private fun String.readable() = filter { it == '\n' || it == '\t' || !it.isISOControl() }.trim()

private fun String.firstWords(): String? =
    lineSequence().map { it.squeezed() }.firstOrNull(String::isNotEmpty)

private fun String.squeezed() = replace(SPACES, " ").trim()

private fun String.site(): String? = LINK.find(this)?.value
    ?.substringAfter("://")
    ?.takeWhile { it !in "/?#" }
    ?.removePrefix("www.")
    ?.takeIf(String::isNotEmpty)

/** An emoji is two characters, and half of one is no text. */
private fun String.cutTo(length: Int): String {
    if (this.length <= length) return this
    val end = if (this[length - 1].isHighSurrogate()) length - 1 else length
    return take(end).trimEnd()
}
