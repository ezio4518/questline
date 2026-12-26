package io.github.ezio4518.questline.core.words

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** The texts around the login and the backup. They are plain in every wording mode. */
object AccountTexts {
    const val TITLE = "Backup"
    const val OFFER =
        "Keeps your tasks safe, and the same on all your phones. The tasks on this phone go into " +
            "the account that you choose."
    const val SIGN_IN = "Sign in with Google"
    const val SIGN_IN_AGAIN = "Sign in"
    const val SIGNING_IN = "Signing in…"
    const val BACK_UP = "Back up now"
    const val RUNNING = "Backing up…"
    const val NOT_YET = "Not backed up yet"

    /** Stands for an account without an address. */
    const val ACCOUNT = "Google account"

    const val OFFLINE =
        "No connection. Your changes wait on this phone and go up later by themselves."
    const val SIGNED_OUT = "Your login has ended. Sign in again to go on. Your tasks are all here."
    const val APP_TOO_OLD =
        "Another phone has a newer Questline. Update this one to go on. Nothing is lost."
    const val FAILED = "The backup didn't work. Questline tries again by itself."

    const val SIGN_IN_OFFLINE = "No connection. Try again when you are online."
    const val NO_GOOGLE =
        "This phone can't sign in with Google. Check that Google Play services is up to date and " +
            "that a Google account is on this phone."
    const val SIGN_IN_FAILED = "The sign-in didn't work. Please try again."
    const val NOT_REMOVED =
        "Nothing was removed, and you are still signed in, because the last changes couldn't be " +
            "backed up."
    const val NOT_DELETED = "The account couldn't be deleted. Please try again when you are online."

    const val SIGN_OUT = "Sign out"
    const val SIGN_OUT_QUESTION = "What about the tasks on this phone? The backup stays either way."
    const val KEEP = "Keep them"
    const val REMOVE = "Remove them"

    const val DELETE = "Delete account"
    const val DELETE_DETAIL = "Removes the backup from the server"
    const val DELETE_WORD = "DELETE"
    const val DELETE_QUESTION =
        "This deletes your account and the backup for all phones, and nobody can bring it back. " +
            "The tasks on this phone stay. Type $DELETE_WORD to go on."
}

/** `Backed up today, 5:20 pm`, or `Backed up Fri 25 Dec, 5:20 pm`. */
fun backedUpText(at: LocalDateTime, today: LocalDate): String =
    "Backed up ${at.date.inSentence(today)}, ${at.time.text()}"
