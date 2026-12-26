package io.github.ezio4518.questline.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.NoticeProblem
import io.github.ezio4518.questline.core.model.Task
import io.github.ezio4518.questline.core.model.WordingMode
import io.github.ezio4518.questline.core.words.CalendarTexts
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.core.words.onboarding
import io.github.ezio4518.questline.core.words.settings
import io.github.ezio4518.questline.feature.components.ChoiceRow
import io.github.ezio4518.questline.feature.components.DayRows
import io.github.ezio4518.questline.feature.components.Notice
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.RowGroup
import io.github.ezio4518.questline.feature.components.ScreenHeader
import io.github.ezio4518.questline.feature.components.ValueRow
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import io.github.ezio4518.questline.feature.components.theme.Spacing

@Composable
internal fun Page(
    step: IntroStep,
    state: OnboardingState,
    login: IntroLogin,
    firstTask: String,
    onFirstTaskChange: (String) -> Unit,
    actions: OnboardingActions
) {
    Intro(step)
    when (step) {
        IntroStep.WELCOME -> LoginStatus(login)
        IntroStep.TIERS, IntroStep.PANEL, IntroStep.PUSHES -> Unit
        IntroStep.RHYTHM -> Rhythm(state, actions)
        IntroStep.PHONE -> Allowances(state, actions)
        IntroStep.FIRST_TASK ->
            FirstTask(firstTask, onFirstTaskChange) { actions.onFinish(firstTask) }
    }
}

/** The picture and the text, side by side when a turned phone has no room for both. */
@Composable
private fun Intro(step: IntroStep) {
    val window = LocalWindowInfo.current.containerSize
    if (window.width > window.height && step.hasPicture) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { StepPicture(step) }
            StepText(step, Modifier.weight(1f))
        }
    } else {
        StepPicture(step)
        StepText(step)
    }
}

@Composable
private fun StepText(step: IntroStep, modifier: Modifier = Modifier) {
    val texts = QuestlineTheme.words.onboarding
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        ScreenHeader(texts.title(step))
        Text(
            text = texts.detail(step),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun LoginStatus(login: IntroLogin) {
    if (login.isSignedIn && !login.isReady) {
        Text(
            text = QuestlineTheme.words.onboarding.gettingTasks,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
    login.problem?.let { Notice(it, QuestlineIcons.Warning) }
}

@Composable
private fun Rhythm(state: OnboardingState, actions: OnboardingActions) {
    val words = QuestlineTheme.words
    val settings = remember(words) { words.settings }
    DayRows(
        settings = state.settings.rules,
        onChange = { change -> actions.onChange { it.copy(rules = change(it.rules)) } }
    )
    RowGroup(settings.appearance) {
        ChoiceRow(
            title = settings.wording,
            choices = WordingMode.entries,
            chosen = state.settings.wording,
            onChoose = { wording -> actions.onChange { it.copy(wording = wording) } },
            label = settings::wording
        )
        Text(
            text = words.onboarding.example(state.settings.wording),
            modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.m),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** What the phone has to allow, each with its reason. */
@Composable
private fun Allowances(state: OnboardingState, actions: OnboardingActions) {
    val texts = QuestlineTheme.words.onboarding
    RowGroup(texts.chooseAny) {
        Allowance(PanelTexts.TITLE, PanelTexts.DETAIL, state.hasPanel, actions.onPanelAsk)
        if (state.hasPanel) {
            Allowance(
                title = texts.battery,
                detail = texts.batteryDetail,
                isOn = state.panel.isSpared,
                onAsk = actions.onBatteryOpen
            )
        }
        Allowance(texts.notices, texts.noticesDetail, state.notices.isAllowed) {
            actions.onNoticeFix(NoticeProblem.BLOCKED)
        }
        Allowance(texts.alarms, texts.alarmsDetail, state.notices.isExact) {
            actions.onNoticeFix(NoticeProblem.LATE)
        }
        Allowance(
            title = CalendarTexts.SHOW,
            detail = CalendarTexts.DETAIL,
            isOn = state.settings.calendar.isOn,
            onAsk = actions.onCalendarConnect
        )
    }
}

@Composable
private fun Allowance(title: String, detail: String, isOn: Boolean, onAsk: () -> Unit) {
    val texts = QuestlineTheme.words.onboarding
    ValueRow(
        title = title,
        value = if (isOn) texts.on else texts.turnOn,
        onClick = onAsk,
        detail = detail,
        enabled = !isOn
    )
}

@Composable
private fun FirstTask(title: String, onTitleChange: (String) -> Unit, onDone: () -> Unit) {
    val words = QuestlineTheme.words
    val focus = remember { FocusRequester() }
    val isTooLong = title.trim().length > Task.MAX_TITLE_LENGTH
    OutlinedTextField(
        value = title,
        onValueChange = onTitleChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        label = { Text(words.onboarding.firstTask) },
        supportingText = if (isTooLong) ({ Text(words.titleTooLong) }) else null,
        isError = isTooLong,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { if (title.isFirstTask) onDone() }),
        singleLine = true
    )
    LaunchedEffect(Unit) { focus.requestFocus() }
}
