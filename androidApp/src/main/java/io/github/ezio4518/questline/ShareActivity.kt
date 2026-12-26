package io.github.ezio4518.questline

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ezio4518.questline.core.data.CommandResult
import io.github.ezio4518.questline.core.data.Quests
import io.github.ezio4518.questline.core.data.SettingsRepository
import io.github.ezio4518.questline.core.data.Surface
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.QuickAdd
import io.github.ezio4518.questline.core.rules.SharedText
import io.github.ezio4518.questline.core.rules.readShared
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.words.ShareTexts
import io.github.ezio4518.questline.core.words.addedTo
import io.github.ezio4518.questline.core.words.words
import io.github.ezio4518.questline.feature.components.QuickAddInput
import io.github.ezio4518.questline.feature.components.QuickAddSheet
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.android.ext.android.inject

/** What the user shares from another app becomes a task, above that app. */
class ShareActivity : ComponentActivity() {
    private val quests: Quests by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val appScope: CoroutineScope by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val shared = intent.sharedText
        if (shared == null) {
            say(ShareTexts.NOTHING)
            finish()
            return
        }
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(null)
            val today by produceState<LocalDate?>(null) { value = quests.today() }
            val ofToday = today
            settings?.takeIf { ofToday != null }?.let {
                QuestlineTheme(it) {
                    QuickAddSheet(
                        today = checkNotNull(ofToday),
                        onAdd = { typed -> add(typed, shared.notes) },
                        onDismiss = ::finish,
                        start = QuickAddInput.plain(shared.title, ofToday),
                        notes = shared.notes
                    )
                }
            }
        }
    }

    private fun add(typed: QuickAdd, notes: String?) {
        val task = typed.toNewTask().let { it.copy(details = it.details.copy(notes = notes)) }
        // The answer may come after this window is gone.
        appScope.launch(Dispatchers.Main) {
            when (quests.send(Command.Add(task), Surface.SHARE)) {
                is CommandResult.Saved -> say(addedTo(typed.plannedDate, quests.today()))
                is CommandResult.Failed ->
                    say(settingsRepository.settings.first().wording.words.notSaved)
            }
        }
        finish()
    }

    private fun say(text: String) =
        Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
}

private val Intent.sharedText: SharedText?
    get() = readShared(
        subject = getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString(),
        text = getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
    )
