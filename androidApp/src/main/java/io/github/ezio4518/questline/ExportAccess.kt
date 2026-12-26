package io.github.ezio4518.questline

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.lifecycle.lifecycleScope
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.Storage
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.error
import io.github.ezio4518.questline.core.words.ExportTexts
import io.github.ezio4518.questline.core.words.tasksAsCsv
import io.github.ezio4518.questline.core.words.words
import io.github.ezio4518.questline.feature.settings.ExportFormat
import java.io.IOException
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone

private enum class ExportEvent { EXPORT_FAILED }

/** What the file is made of. */
internal class ExportSource(
    private val storage: Storage,
    private val settings: SettingsRepository
) {
    suspend fun text(format: ExportFormat): String = when (format) {
        ExportFormat.JSON -> storage.asJson(Clock.System.now())
        ExportFormat.CSV -> tasksAsCsv(
            storage.allTasks(),
            settings.settings.first().wording.words,
            TimeZone.currentSystemDefault()
        )
    }
}

/**
 * Asks where the file goes and writes it. The system's own screen for that gives access to this one
 * file, so the app needs no permission for the storage. Make one while the activity is being created.
 *
 * @param appScope a half written file helps nobody, so the writing goes on without the activity.
 */
internal class ExportAccess(
    private val activity: ComponentActivity,
    private val source: ExportSource,
    private val quests: Quests,
    private val appScope: CoroutineScope,
    private val logger: Logger
) {
    // Two questions, because the answer can come back after Android ended the app, and must still
    // know its format.
    private val json = question(ExportFormat.JSON, "application/json")
    private val csv = question(ExportFormat.CSV, "text/csv")

    fun export(format: ExportFormat) {
        activity.lifecycleScope.launch {
            try {
                when (format) {
                    ExportFormat.JSON -> json
                    ExportFormat.CSV -> csv
                }.launch(ExportTexts.fileName(quests.today()))
            } catch (_: ActivityNotFoundException) {
                say(ExportTexts.NO_FILES)
            }
        }
    }

    private fun question(format: ExportFormat, type: String): ActivityResultLauncher<String> =
        activity.registerForActivityResult(CreateDocument(type)) { place ->
            if (place != null) appScope.launch(Dispatchers.Main) { write(format, place) }
        }

    private suspend fun write(format: ExportFormat, place: Uri) {
        val isSaved = withContext(Dispatchers.IO) {
            try {
                // Cut to nothing first, or the end of a longer old file would stay.
                val file = activity.applicationContext.contentResolver.openOutputStream(place, "wt")
                file?.use { it.write(source.text(format).toByteArray()) } != null
            } catch (e: IOException) {
                logger.error(ExportEvent.EXPORT_FAILED, e)
                false
            }
        }
        say(if (isSaved) ExportTexts.SAVED else ExportTexts.NOT_SAVED)
    }

    private fun say(text: String) =
        Toast.makeText(activity.applicationContext, text, Toast.LENGTH_SHORT).show()
}
