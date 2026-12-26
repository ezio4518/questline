package io.github.ezio4518.questline.core.words

import io.github.ezio4518.questline.core.model.IntroStep
import io.github.ezio4518.questline.core.model.Tier
import io.github.ezio4518.questline.core.model.WordingMode

/** The pages for a new user. They are plain in every wording mode, around the names of the tiers. */
class OnboardingTexts internal constructor(private val words: Words) {
    val withoutAccount = "Start without an account"
    val gettingTasks = "Getting your tasks…"
    val next = "Next"
    val skip = "Skip"
    val start = "Start"

    /** Shown again from Settings. */
    val again = "How Questline works"
    val againDetail = "The pages from the first start"

    val firstTask = "Your main thing today"
    val chooseAny = "Turn on what you like"
    val on = "On"
    val turnOn = "Turn on"
    val notices = "Notifications"
    val noticesDetail = "Your reminders, and a short word in the morning and the evening."
    val alarms = "Alarms on the minute"
    val alarmsDetail = "Without it, a reminder can come late."
    val battery = "Keep the panel running"
    val batteryDetail = "The battery saver may stop it otherwise."

    /** Tasks for the pictures, from the first tier to the last. */
    val examples = listOf(
        Tier.MAIN to "Submit the visa form",
        Tier.SIDE to "Go to the gym",
        Tier.BONUS to "Sort old photos"
    )

    fun title(step: IntroStep): String = when (step) {
        IntroStep.WELCOME -> "Questline"
        IntroStep.TIERS -> "What matters, on top"
        IntroStep.PANEL -> "One swipe away"
        IntroStep.PUSHES -> "Nothing gets lost"
        IntroStep.RHYTHM -> "Your day"
        IntroStep.PHONE -> "What your phone should allow"
        IntroStep.FIRST_TASK -> "What's the one thing you need to do today?"
    }

    fun detail(step: IntroStep): String = when (step) {
        IntroStep.WELCOME ->
            "A short list of what matters today, one swipe away from any app. Sign in to keep it " +
                "safe, and the same on all your phones."

        IntroStep.TIERS ->
            "${words.tier(Tier.MAIN)} has to happen today. ${words.tier(Tier.SIDE)} can move. " +
                "${words.tier(Tier.BONUS)} is an extra, with no guilt. The place in the list is " +
                "the priority."

        IntroStep.PANEL ->
            "A thin handle sits at the edge of the screen, above any app. Swipe it in, tick " +
                "something off, and go on."

        IntroStep.PUSHES ->
            "Not today? Push it to tomorrow. The task counts every push, and after the third one " +
                "you decide: do it, pick a date, or let it go."

        IntroStep.RHYTHM -> "For your free time, your reminders, and the moment a new day starts."
        IntroStep.PHONE -> "Each one has a job. You can skip them all, and find them in Settings."
        IntroStep.FIRST_TASK -> "It goes on top of your list, as ${words.tier(Tier.MAIN)}."
    }

    /** For TalkBack. */
    fun progress(number: Int, count: Int): String = "Page $number of $count"

    /** A few names from [mode], so that the choice needs no explaining. */
    fun example(mode: WordingMode): String = with(mode.words) {
        listOf(tier(Tier.MAIN), tier(Tier.SIDE), cleanSweep).joinToString(" · ")
    }
}

val Words.onboarding: OnboardingTexts get() = OnboardingTexts(this)
