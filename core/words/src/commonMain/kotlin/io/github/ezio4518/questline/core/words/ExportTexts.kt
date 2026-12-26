package io.github.ezio4518.questline.core.words

import kotlinx.datetime.LocalDate

/** The texts around saving the tasks in a file. They are plain in every wording mode. */
object ExportTexts {
    const val JSON = "Export everything"
    const val JSON_DETAIL = "A JSON file with tasks, history and settings"
    const val CSV = "Export the tasks"
    const val CSV_DETAIL = "A CSV file for Excel or Google Sheets"
    const val SAVED = "Saved"
    const val NOT_SAVED = "The file couldn't be saved. Please try again."
    const val NO_FILES = "This phone has no app to save files with."

    /** Without the ending, which the system adds. */
    fun fileName(today: LocalDate): String = "questline-$today"
}
