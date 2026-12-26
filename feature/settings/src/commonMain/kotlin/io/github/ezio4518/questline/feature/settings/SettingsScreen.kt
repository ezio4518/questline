package io.github.ezio4518.questline.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.Settings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.model.WordingMode
import io.github.ezio4518.questline.core.words.SettingsTexts
import io.github.ezio4518.questline.core.words.settings
import io.github.ezio4518.questline.core.words.text
import io.github.ezio4518.questline.feature.components.ChoiceRow
import io.github.ezio4518.questline.feature.components.Notice
import io.github.ezio4518.questline.feature.components.NumberRow
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.ScreenHeader
import io.github.ezio4518.questline.feature.components.SwitchRow
import io.github.ezio4518.questline.feature.components.TimeDialog
import io.github.ezio4518.questline.feature.components.ValueRow
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing
import kotlinx.datetime.LocalTime

internal typealias OnChange = ((AppSettings) -> AppSettings) -> Unit

@Composable
fun SettingsScreen(
    state: SettingsState,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onPanelAsk: () -> Unit,
    onBatteryOpen: () -> Unit,
    onNoticesOpen: () -> Unit,
    onAlarmsOpen: () -> Unit,
    onCalendarConnect: () -> Unit,
    onCalendarFix: (CalendarProblem) -> Unit,
    modifier: Modifier = Modifier,
    account: AccountState = AccountState(),
    accountActions: AccountActions = AccountActions(),
    messageBar: @Composable () -> Unit = {}
) {
    val words = QuestlineTheme.words
    val texts = remember(words) { words.settings }
    Scaffold(modifier = modifier, snackbarHost = messageBar) { insets ->
        Column(
            modifier = Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl)
        ) {
            ScreenHeader(texts.title)
            if (state.notSaved) Notice(words.notSaved, QuestlineIcons.Warning)
            AccountRows(account, accountActions)
            Day(state.settings.rules, texts, onChange)
            Behaviour(state.settings.rules, texts, onChange)
            CalendarRows(
                isOn = state.settings.calendar.isOn,
                calendar = state.calendar,
                onChange = onChange,
                onConnect = onCalendarConnect,
                onFix = onCalendarFix
            )
            NoticeRows(
                health = state.noticeHealth,
                muted = state.settings.mutedNotices,
                alarmsNeedPermission = state.about.alarmsNeedPermission,
                onChange = onChange,
                onOpen = onNoticesOpen,
                onAlarmsOpen = onAlarmsOpen
            )
            PanelRows(state, onChange, onPanelAsk, onBatteryOpen)
            Appearance(state.settings, state.about.hasWallpaperColors, texts, onChange)
            RowGroup(texts.data) {
                SwitchRow(
                    title = texts.shareUsage,
                    checked = state.settings.shareUsage,
                    onCheckedChange = { on -> onChange { it.copy(shareUsage = on) } },
                    detail = texts.shareUsageDetail
                )
            }
            RowGroup(texts.about) {
                Text(
                    text = texts.version(state.about.version),
                    modifier = Modifier.padding(Spacing.l),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

/** The times of the day that can be set. */
private enum class DayTime { BOUNDARY, WAKE, SLEEP }

@Composable
private fun Day(settings: Settings, texts: SettingsTexts, onChange: OnChange) {
    var editing by rememberSaveable { mutableStateOf<DayTime?>(null) }
    RowGroup(texts.day) {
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
            onValueChange = { cap -> onChange.rules { it.copy(mainQuestCap = cap) } },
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
                onChange.rules { it.with(time, picked) }
            },
            onDismiss = { editing = null }
        )
    }
}

private fun OnChange.rules(change: (Settings) -> Settings) =
    invoke { it.copy(rules = change(it.rules)) }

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

@Composable
private fun Behaviour(settings: Settings, texts: SettingsTexts, onChange: OnChange) {
    RowGroup(texts.behaviour) {
        SwitchRow(
            title = texts.escalation,
            checked = settings.escalation,
            onCheckedChange = { on -> onChange.rules { it.copy(escalation = on) } },
            detail = texts.escalationDetail
        )
        SwitchRow(
            title = texts.autoRollover,
            checked = settings.autoRollover,
            onCheckedChange = { on -> onChange.rules { it.copy(autoRollover = on) } },
            detail = texts.autoRolloverDetail
        )
    }
}

@Composable
private fun Appearance(
    settings: AppSettings,
    hasWallpaperColors: Boolean,
    texts: SettingsTexts,
    onChange: OnChange
) {
    RowGroup(texts.appearance) {
        ChoiceRow(
            title = texts.theme,
            choices = ThemeMode.entries,
            chosen = settings.theme,
            onChoose = { theme -> onChange { it.copy(theme = theme) } },
            label = texts::theme
        )
        if (hasWallpaperColors) {
            SwitchRow(
                title = texts.wallpaperColors,
                checked = settings.wallpaperColors,
                onCheckedChange = { on -> onChange { it.copy(wallpaperColors = on) } },
                detail = texts.wallpaperColorsDetail
            )
        }
        ChoiceRow(
            title = texts.wording,
            choices = WordingMode.entries,
            chosen = settings.wording,
            onChoose = { wording -> onChange { it.copy(wording = wording) } },
            label = texts::wording
        )
    }
}

@Preview
@Composable
private fun SettingsPreview() {
    QuestlineTheme {
        SettingsScreen(
            state = SettingsState(AppSettings(), AboutApp("1.0", hasWallpaperColors = true)),
            onChange = {},
            onPanelAsk = {},
            onBatteryOpen = {},
            onNoticesOpen = {},
            onAlarmsOpen = {},
            onCalendarConnect = {},
            onCalendarFix = {}
        )
    }
}
