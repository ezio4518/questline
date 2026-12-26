package io.github.ezio4518.questline.core.rules

import io.github.ezio4518.questline.core.model.EventItem

private val VERBS = setOf("pay", "call", "submit", "buy", "book")

/** Whether it is something to do and not somewhere to be, as "Pay rent" with nobody invited. */
fun EventItem.soundsLikeTask(): Boolean {
    val words = title.lowercase().split(' ').filter { it.isNotBlank() }
    return !hasGuests && words.size > 1 && words.first() in VERBS
}
