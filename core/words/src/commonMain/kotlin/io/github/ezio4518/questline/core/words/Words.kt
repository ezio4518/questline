package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.Outcome
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.model.WordingMode

/**
 * Every text of the app. A wording mode is one object that fills all of this in, so a new mode or
 * language is one new file, and the compiler finds a text that it forgot.
 *
 * Slang is only for labels and celebrations. Texts about errors, accounts and data are plain, so
 * they stand here once and both modes share them.
 */
interface Words {
    fun tier(tier: Tier): String

    /** The badge of a task that was pushed [count] times. */
    fun pushBadge(count: Int): String

    fun outcome(outcome: Outcome): String

    /** Said when a task is finished. It is number [count] of the day. */
    fun win(outcome: Outcome, count: Int): String

    fun greeting(name: String?): String

    fun mainDone(done: Int, total: Int): String

    /** Shown when more than [cap] tasks are in the first tier. */
    fun stacked(cap: Int): String

    fun streak(days: Int): String

    val doneToday: String
    val cleanSweep: String
    val cleanSweepDetail: String
    val emptyToday: String
    val emptyMain: String
    val addTask: String
    val newTask: String

    /** The place for tasks without a date. */
    val vault: String
    val vaultDetail: String
    val emptyVault: String

    /** The button that closes a task for good, and [wasLetGo] is what the app says after it. */
    val letGo: String
    val wasLetGo: String
    val finalBossTitle: String
    val finalBossHint: String

    val rituals: RitualWords

    val notices: NoticeWords

    val mainTomorrow: String get() = "${tier(Tier.MAIN)} tomorrow"
    val today: String get() = "Today"
    val upcoming: String get() = "Upcoming"
    val upcomingDetail: String get() = "The next 7 days and later. Hold a task to drag it."
    val freeDay: String get() = "Free day"
    val search: String get() = "Search"
    val clearSearch: String get() = "Clear the search"
    val emptyTier: String get() = "Nothing here"
    val overdue: String get() = "Overdue"
    val quickAddExample: String get() = "pay rent tmrw 9am !"
    val quickAddDefault: String get() = "No date word? It lands today, in ${tier(Tier.SIDE)}."
    val quickAddDefaultInVault: String get() = "No date word? It waits in $vault."
    val quickAddHelp: String
        get() = "Type ! for ${tier(Tier.MAIN)}, ? for ${tier(Tier.BONUS)}"
    val titleTooLong: String
        get() = "A title can have ${Task.MAX_TITLE_LENGTH} characters at most"
    val add: String get() = "Add"
    val cancel: String get() = "Cancel"
    val save: String get() = "Save"
    val remove: String get() = "Remove"
    val back: String get() = "Back"
    val more: String get() = "More"
    val moveUp: String get() = "Move up"
    val moveDown: String get() = "Move down"
    val openDetails: String get() = "Open details"
    val done: String get() = "Done"
    val notDone: String get() = "Not done yet"
    val push: String get() = "Push"
    val keep: String get() = "Keep"
    val sendAllToVault: String get() = "Send all to $vault"
    val doItToday: String get() = "Do it today"
    val pickDate: String get() = "Pick a date"
    val duplicate: String get() = "Duplicate"
    val delete: String get() = "Delete"
    val undo: String get() = "Undo"
    val confirmPush: String get() = "This was a ${tier(Tier.MAIN)}. Push to tomorrow?"
    val confirmPushDetail: String get() = "It moves to the top of tomorrow, with an Overdue tag."
    val notSaved: String get() = "That couldn't be saved. Please try again."
    val wasDeleted: String get() = "Deleted"
    val stepWasRemoved: String get() = "Step removed"
    val wasDuplicated: String get() = "Copied"

    /** What TalkBack says for the badge, which shows only an arrow and a number. */
    fun pushedTimes(count: Int): String = if (count == 1) "Pushed once" else "Pushed $count times"

    fun nothingFound(query: String): String = "Nothing found for “$query”"

    fun removeToken(token: String): String = "Remove $token"
}

val WordingMode.words: Words
    get() = when (this) {
        WordingMode.GEN_Z -> GenZWords
        WordingMode.CLASSIC -> ClassicWords
    }
