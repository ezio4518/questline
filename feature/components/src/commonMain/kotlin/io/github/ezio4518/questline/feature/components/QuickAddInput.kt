package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import kotlinx.datetime.LocalDate

/**
 * What the user typed, and the highlights that they tapped away.
 *
 * @property ignored places in [text] that stay part of the title.
 */
@Immutable
data class QuickAddInput(val text: String = "", val ignored: Set<IntRange> = emptySet()) {
    fun read(today: LocalDate): QuickAdd = parseQuickAdd(text, today, ignored)

    fun without(token: QuickAdd.Token): QuickAddInput =
        copy(ignored = ignored.plusElement(token.range))

    /**
     * The same input after the user typed. A tapped-away word moves along with its text, and
     * counts again once the user changes it.
     */
    fun edited(newText: String): QuickAddInput {
        val sameStart = text.commonPrefixWith(newText).length
        val sameEnd = text.drop(sameStart).commonSuffixWith(newText.drop(sameStart)).length
        val changedUntil = text.length - sameEnd
        val shift = newText.length - text.length
        val kept = ignored.mapNotNull { range ->
            when {
                range.last < sameStart -> range
                range.first >= changedUntil -> range.first + shift..range.last + shift
                else -> null
            }
        }
        return QuickAddInput(newText, kept.toSet())
    }

    companion object {
        /** [text] as it is. No word of it is taken for a day or a tier. */
        fun plain(text: String, today: LocalDate): QuickAddInput {
            var input = QuickAddInput(text)
            // Without the first `9am`, a second one counts, so one round is not enough.
            while (true) {
                val tokens = input.read(today).tokens
                if (tokens.isEmpty()) return input
                input = tokens.fold(input, QuickAddInput::without)
            }
        }

        /** Android can keep only simple values, such as a list of texts and numbers. */
        val Saver: Saver<QuickAddInput, Any> = listSaver<QuickAddInput, Any>(
            save = { input ->
                buildList {
                    add(input.text)
                    input.ignored.forEach {
                        add(it.first)
                        add(it.last)
                    }
                }
            },
            restore = { saved ->
                val places = saved.drop(1).chunked(2) { (from, to) -> (from as Int)..(to as Int) }
                QuickAddInput(saved.first() as String, places.toSet())
            }
        )
    }
}

internal val QuickAdd.isTooLong: Boolean get() = title.length > Task.MAX_TITLE_LENGTH

internal val QuickAdd.canBeAdded: Boolean get() = title.isNotEmpty() && !isTooLong
