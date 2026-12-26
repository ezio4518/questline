package io.github.ezio4518.questline.feature.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.words.SettingsTexts
import io.github.ezio4518.questline.core.words.settings
import io.github.ezio4518.questline.core.words.text
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import kotlinx.datetime.LocalTime

/** The times of the day that can be set. */
private enum class DayTime { BOUNDARY, WAKE, SLEEP }

/** The times that the day is made of, and how much fits into its first tier. */
@Composable
fun DayRows(
    settings: Settings,
    onChange: ((Settings) -> Settings) -> Unit,
    modifier: Modifier = Modifier
) {
    val words = QuestlineTheme.words
    val texts = remember(words) { words.settings }
    var editing by rememberSaveable { mutableStateOf<DayTime?>(null) }
    RowGroup(texts.day, modifier) {
        for (time in DayTime.entries) {
            ValueRow(
                title = texts.of(time),
                value = settings.of(time).text(),
                onClick = { editing = time },
                detail = texts.dayBoundaryDetail.takeIf { time == DayTime.BOUNDARY }
            )
        }
        NumberRow(
            title = texts.mainCap,
            value = settings.mainQuestCap,
            range = Settings.MIN_MAIN_QUEST_CAP..Settings.MAX_MAIN_QUEST_CAP,
            onValueChange = { cap -> onChange { it.copy(mainQuestCap = cap) } },
            fewer = texts.fewer,
            more = texts.more,
            detail = texts.mainCapDetail
        )
    }
    editing?.let { time ->
        TimeDialog(
            title = texts.of(time),
            time = settings.of(time),
            onPick = { picked ->
                editing = null
                onChange { it.with(time, picked) }
            },
            onDismiss = { editing = null }
        )
    }
}

private fun SettingsTexts.of(time: DayTime) = when (time) {
    DayTime.BOUNDARY -> dayBoundary
    DayTime.WAKE -> wake
    DayTime.SLEEP -> sleep
}

private fun Settings.of(time: DayTime) = when (time) {
    DayTime.BOUNDARY -> dayBoundary
    DayTime.WAKE -> wake
    DayTime.SLEEP -> sleep
}

private fun Settings.with(time: DayTime, value: LocalTime) = when (time) {
    DayTime.BOUNDARY -> copy(dayBoundary = value)
    DayTime.WAKE -> copy(wake = value)
    DayTime.SLEEP -> copy(sleep = value)
}
