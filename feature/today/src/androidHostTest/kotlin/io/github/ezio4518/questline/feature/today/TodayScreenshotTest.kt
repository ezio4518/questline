package io.github.ezio4518.questline.feature.today

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.ezio4518.questline.core.model.CalendarProblem
import io.github.ezio4518.questline.core.model.CalendarSnapshot
import io.github.ezio4518.questline.core.model.Ritual
import io.github.ezio4518.questline.core.rules.Command
import io.github.ezio4518.questline.core.rules.parseQuickAdd
import io.github.ezio4518.questline.core.rules.toNewTask
import io.github.ezio4518.questline.core.words.ClassicWords
import io.github.ezio4518.questline.core.words.GenZWords
import io.github.ezio4518.questline.core.words.Words
import io.github.ezio4518.questline.feature.components.theme.QuestlineTheme
import org.junit.Rule
import org.junit.Test

/** Draws the whole screen on a 6.1 inch phone and compares it with the saved picture. */
class TodayScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = PHONE)

    private val now = sampleNow()

    private fun shoot(
        today: TodayState = sampleToday(),
        words: Words = GenZWords,
        dark: Boolean = true
    ) = paparazzi.snapshot {
        QuestlineTheme(dark = dark, words = words) {
            TodayScreen(today, {}, {}, {}, {}, {})
        }
    }

    @Test
    fun genZ() = shoot()

    @Test
    fun classic() = shoot(words = ClassicWords)

    @Test
    fun morning() = shoot(sampleToday().copy(ritual = Ritual.LOCK_IN))

    @Test
    fun light() = shoot(dark = false)

    @Test
    fun largestFontGenZ() {
        paparazzi.unsafeUpdateConfig(LARGEST_FONT)
        shoot()
    }

    @Test
    fun largestFontClassic() {
        paparazzi.unsafeUpdateConfig(LARGEST_FONT)
        shoot(words = ClassicWords)
    }

    @Test
    fun emptyDay() {
        val state = fakeState(now).copy(tasks = emptyList(), records = emptyList())
        shoot(todayState(state, CalendarSnapshot.Off, now, name = null))
    }

    @Test
    fun cleanSweep() {
        val fake = FakeToday(now)
        for (task in fake.today.tiers.first().tasks) fake.send(Command.Complete(task.id))
        shoot(fake.today)
    }

    @Test
    fun calendarExpired() {
        val broken = CalendarSnapshot.Broken(CalendarProblem.NOT_ALLOWED)
        shoot(todayState(fakeState(now), broken, now, name = "Gufran"))
    }

    @Test
    fun stackedMainQuest() {
        val fake = FakeToday(now)
        for (text in listOf("Call the bank !", "Renew bike insurance !", "Book flight home !")) {
            fake.send(Command.Add(parseQuickAdd(text, now.today).toNewTask()))
        }
        shoot(fake.today)
    }

    private companion object {
        val PHONE = DeviceConfig.PIXEL_6A

        /** The largest font of Android, on a page long enough to show all of the list. */
        val LARGEST_FONT = PHONE.copy(screenHeight = 5600, fontScale = 2f)
    }
}
