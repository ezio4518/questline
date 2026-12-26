package io.github.ezio4518.questline.feature.shell

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.ezio4518.questline.core.model.NoticeProblem
import io.github.ezio4518.questline.core.model.PanelProblem
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.model.TaskId
import io.github.ezio4518.questline.core.words.NoticeTexts
import io.github.ezio4518.questline.core.words.PanelTexts
import io.github.ezio4518.questline.feature.components.CheerHost
import io.github.ezio4518.questline.feature.components.MeetingActions
import io.github.ezio4518.questline.feature.components.Notice
import io.github.ezio4518.questline.feature.components.QuestlineIcons
import io.github.ezio4518.questline.feature.components.TaskAction
import io.github.ezio4518.questline.feature.components.theme.Spacing
import io.github.ezio4518.questline.feature.details.DetailsRoute
import io.github.ezio4518.questline.feature.onboarding.IntroLogin
import io.github.ezio4518.questline.feature.onboarding.OnboardingRoute
import io.github.ezio4518.questline.feature.prompts.MessageBar
import io.github.ezio4518.questline.feature.prompts.Prompts
import io.github.ezio4518.questline.feature.prompts.PromptsViewModel
import io.github.ezio4518.questline.feature.rituals.CatchUpRoute
import io.github.ezio4518.questline.feature.rituals.LockInRoute
import io.github.ezio4518.questline.feature.rituals.MissedDays
import io.github.ezio4518.questline.feature.rituals.OpenRitual
import io.github.ezio4518.questline.feature.rituals.WrapUpRoute
import io.github.ezio4518.questline.feature.settings.AccountState
import io.github.ezio4518.questline.feature.settings.AccountViewModel
import io.github.ezio4518.questline.feature.settings.ExportFormat
import io.github.ezio4518.questline.feature.settings.GoogleLogin
import io.github.ezio4518.questline.feature.settings.SettingsRoute
import io.github.ezio4518.questline.feature.settings.text
import io.github.ezio4518.questline.feature.today.TodayRoute
import io.github.ezio4518.questline.feature.upcoming.UpcomingRoute
import io.github.ezio4518.questline.feature.vault.VaultRoute
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** What can be on the screen. */
private sealed interface Screen {
    data object Intro : Screen

    data class OfTab(val tab: Tab) : Screen

    data class OfRitual(val ritual: Ritual) : Screen

    data object CatchUp : Screen

    data class Details(val id: String) : Screen
}

/**
 * The whole app below the theme: the screens, the questions above them and the message bar.
 *
 * @param showsIntro the pages for a new user stand in place of everything else.
 * @param panelProblem is shown on Today and leads to Settings.
 * @param offer stands on Today until [onOfferAnswer] gets the answer.
 * @param noticeProblem is shown on Today, and a tap on it calls [onNoticeFix].
 */
@Composable
fun QuestlineShell(
    calendar: CalendarActions,
    google: GoogleLogin,
    onExport: (ExportFormat) -> Unit,
    modifier: Modifier = Modifier,
    showsIntro: Boolean = false,
    panelProblem: PanelProblem? = null,
    offer: Offer? = null,
    onOfferAnswer: (Offer, Boolean) -> Unit = { _, _ -> },
    noticeProblem: NoticeProblem? = null,
    onNoticeFix: (NoticeProblem) -> Unit = {},
    prompts: PromptsViewModel = koinViewModel(),
    rituals: OpenRitual = koinViewModel(),
    missed: MissedDays = koinInject()
) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    val openTask by prompts.openTask.collectAsStateWithLifecycle()
    val openRitual by rituals.ritual.collectAsStateWithLifecycle()
    val missedTasks by missed.tasksByDay.collectAsStateWithLifecycle()
    val prompt by prompts.prompt.collectAsStateWithLifecycle()
    val message by prompts.message.collectAsStateWithLifecycle()
    val banners = listOfNotNull(
        noticeProblem?.let { Banner(NoticeTexts.problem(it)) { onNoticeFix(it) } },
        panelProblem?.let(PanelTexts::problem)?.let { Banner(it) { tab = Tab.SETTINGS } }
    )
    val meetings = remember(calendar, prompts) { meetingActions(calendar, prompts) }
    val screen = @Composable { screen: Screen ->
        ScreenContent(
            screen = screen,
            banner = bannersAbove(banners, offer, onOfferAnswer),
            calendar = calendar,
            google = google,
            meetings = meetings,
            onAction = prompts::act,
            onNoticeFix = onNoticeFix,
            onExport = onExport,
            onTaskClose = prompts::closeTask,
            onRitualOpen = rituals::show,
            onRitualClose = rituals::close,
            onCatchUpClose = missed::close
        ) {
            MessageBar(message, prompts::undo, prompts::forget)
        }
    }

    // Every tab has its own entry all the time, so it is as the user left it after a visit to
    // another one.
    val intro = entriesOf(if (showsIntro) Screen.Intro else null, screen)
    val tabs = Tab.entries.associateWith { entriesOf(Screen.OfTab(it), screen) }
    val ritual = entriesOf(openRitual?.let(Screen::OfRitual), screen)
    val catchUp = entriesOf(missedTasks?.let { Screen.CatchUp }, screen)
    val details = entriesOf(openTask?.let(Screen::Details), screen)
    val above = ritual + catchUp + details
    val showsTabs = !showsIntro && above.isEmpty()
    CheerHost(prompts.cheers, modifier) {
        TabFrame(tab, onTabChange = { tab = it }, showsTabs = showsTabs) {
            NavDisplay(
                // Today is below every other tab, so that Back leads there first and then out.
                entries = intro.ifEmpty { setOf(Tab.TODAY, tab).flatMap(tabs::getValue) + above },
                transitionSpec = { fade() },
                popTransitionSpec = { fade() },
                predictivePopTransitionSpec = { fade() },
                onBack = {
                    when {
                        openTask != null -> prompts.closeTask()
                        missedTasks != null -> missed.close()
                        openRitual != null -> rituals.close()
                        else -> tab = Tab.TODAY
                    }
                }
            )
        }
    }
    if (!showsIntro) Prompts(prompt, prompts::answer)
}

@Composable
private fun ScreenContent(
    screen: Screen,
    banner: (@Composable () -> Unit)?,
    calendar: CalendarActions,
    google: GoogleLogin,
    meetings: MeetingActions,
    onAction: (TaskAction) -> Unit,
    onNoticeFix: (NoticeProblem) -> Unit,
    onExport: (ExportFormat) -> Unit,
    onTaskClose: () -> Unit,
    onRitualOpen: (Ritual) -> Unit,
    onRitualClose: () -> Unit,
    onCatchUpClose: () -> Unit,
    messageBar: @Composable () -> Unit
) = when (screen) {
    Screen.Intro -> IntroRoute(koinViewModel(), google, onNoticeFix, calendar::connect)

    is Screen.Details -> DetailsRoute(
        viewModel = koinViewModel { parametersOf(TaskId(screen.id)) },
        onAction = onAction,
        onBack = onTaskClose,
        messageBar = messageBar
    )

    Screen.CatchUp -> CatchUpRoute(koinViewModel(), onAction, onCatchUpClose, messageBar)

    is Screen.OfRitual -> when (screen.ritual) {
        Ritual.LOCK_IN -> LockInRoute(
            viewModel = koinViewModel(),
            onAction = onAction,
            onClose = onRitualClose,
            meetingActions = meetings,
            onCalendarFix = calendar::fix,
            messageBar = messageBar
        )

        Ritual.WRAP_UP -> WrapUpRoute(koinViewModel(), onAction, onRitualClose, messageBar)
    }

    is Screen.OfTab -> when (screen.tab) {
        Tab.TODAY -> TodayRoute(
            viewModel = koinViewModel(),
            onAction = onAction,
            onRitualOpen = onRitualOpen,
            onEventOpen = calendar::open,
            onCalendarFix = calendar::fix,
            messageBar = messageBar,
            banner = banner
        )

        Tab.UPCOMING ->
            UpcomingRoute(koinViewModel(), onAction, meetings, calendar::fix, messageBar)

        Tab.VAULT -> VaultRoute(koinViewModel(), onAction, messageBar)
        Tab.SETTINGS ->
            SettingsRoute(
                viewModel = koinViewModel(),
                accountViewModel = koinViewModel(),
                google = google,
                onCalendarConnect = calendar::connect,
                onCalendarFix = calendar::fix,
                onExport = onExport,
                messageBar = messageBar
            )
    }
}

@Composable
private fun IntroRoute(
    account: AccountViewModel,
    google: GoogleLogin,
    onNoticeFix: (NoticeProblem) -> Unit,
    onCalendarConnect: () -> Unit
) {
    val state by account.state.collectAsStateWithLifecycle()
    OnboardingRoute(
        viewModel = koinViewModel(),
        login = state?.toIntroLogin() ?: IntroLogin(),
        onSignIn = { account.signIn(google) },
        onNoticeFix = onNoticeFix,
        onCalendarConnect = onCalendarConnect
    )
}

private fun AccountState.toIntroLogin(): IntroLogin {
    val isSignedIn = backup.user != null
    val hasTried = backup.syncedAt != null || backup.problem != null
    return IntroLogin(
        isSignedIn = isSignedIn,
        isBusy = isBusy,
        isReady = isSignedIn && !isBusy && !backup.isRunning && hasTried,
        problem = problem?.text()
    )
}

private fun meetingActions(calendar: CalendarActions, prompts: PromptsViewModel) = MeetingActions(
    onOpen = calendar::open,
    onPrepare = { prompts.addTask(it, isPrep = true) },
    onAnswer = { meeting, isWanted ->
        if (isWanted) prompts.addTask(meeting, isPrep = false)
        calendar.answered(meeting.link.id)
    }
)

/** Something on the phone that the user can put right with a tap. */
private class Banner(val text: String, val onClick: () -> Unit)

private fun bannersAbove(
    banners: List<Banner>,
    offer: Offer?,
    onOfferAnswer: (Offer, Boolean) -> Unit
): (@Composable () -> Unit)? {
    if (banners.isEmpty() && offer == null) return null
    return {
        Column {
            for (banner in banners) {
                Notice(
                    text = banner.text,
                    icon = QuestlineIcons.Warning,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = banner.onClick)
                        .padding(bottom = Spacing.l)
                )
            }
            if (offer != null) {
                OfferCard(
                    offer = offer,
                    onAnswer = { onOfferAnswer(offer, it) },
                    modifier = Modifier.padding(bottom = Spacing.l)
                )
            }
        }
    }
}

/** The entry of [screen], or none. What the screen remembers goes away together with its entry. */
@Composable
private fun entriesOf(
    screen: Screen?,
    content: @Composable (Screen) -> Unit
): List<NavEntry<Screen>> = rememberDecoratedNavEntries(
    backStack = listOfNotNull(screen),
    entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator()
    ),
    entryProvider = { NavEntry(it) { key -> content(key) } }
)

private const val FADE_MS = 200

private fun fade(): ContentTransform = fadeIn(tween(FADE_MS)) togetherWith fadeOut(tween(FADE_MS))
