package io.github.ezio4518.questline.core.model

import kotlin.jvm.JvmInline

/**
 * Position in a list, as text that sorts. A drag between "a" and "b" needs only one new rank, such
 * as "ai", so no other row changes.
 *
 * Only 0-9 and a-z, because databases disagree on how capitals sort. It can't end in 0, because
 * nothing sorts between "a" and "a0".
 */
@JvmInline
value class Rank(val value: String) : Comparable<Rank> {
    init {
        require(value.isNotEmpty() && value.all { it in ALPHABET }) { "A rank uses 0-9 and a-z" }
        require(!value.endsWith(ALPHABET.first())) { "A rank can't end in 0" }
    }

    override fun compareTo(other: Rank): Int = value.compareTo(other.value)

    companion object {
        const val ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz"
    }
}
