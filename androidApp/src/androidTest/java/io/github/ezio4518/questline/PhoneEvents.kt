package io.github.ezio4518.questline

import android.Manifest.permission.READ_CALENDAR
import android.Manifest.permission.WRITE_CALENDAR
import android.app.UiAutomation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import androidx.annotation.RequiresApi
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ezio4518.questline.core.model.CalendarId
import java.util.TimeZone
import org.junit.rules.ExternalResource

private const val ACCOUNT = "me@questline.test"

/** What the app calls the calendar of the tests. */
val TEST_CALENDAR = CalendarId("$ACCOUNT/$ACCOUNT")

/** A calendar of its own in the phone's real store. The app may read it, and only tests write. */
@RequiresApi(29)
class PhoneEvents : ExternalResource() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val phone: UiAutomation = instrumentation.uiAutomation
    private var calendar = 0L

    override fun before() {
        phone.grantRuntimePermission(instrumentation.targetContext.packageName, READ_CALENDAR)
        calendar = change {
            val values = ContentValues().apply {
                put(Calendars.ACCOUNT_NAME, ACCOUNT)
                put(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
                put(Calendars.OWNER_ACCOUNT, ACCOUNT)
                put(Calendars.NAME, ACCOUNT)
                put(Calendars.CALENDAR_DISPLAY_NAME, "Test calendar")
                put(Calendars.CALENDAR_ACCESS_LEVEL, Calendars.CAL_ACCESS_OWNER)
                put(Calendars.SYNC_EVENTS, 1)
            }
            ContentUris.parseId(checkNotNull(insert(CALENDARS, values)))
        }
    }

    override fun after() {
        change { delete(ContentUris.withAppendedId(CALENDARS, calendar), null, null) }
    }

    fun add(title: String, inMinutes: Int): Uri = change {
        val start = System.currentTimeMillis() + inMinutes * MINUTE_MS
        val values = ContentValues().apply {
            put(Events.CALENDAR_ID, calendar)
            put(Events.TITLE, title)
            put(Events.DTSTART, start)
            put(Events.DTEND, start + HALF_HOUR_MS)
            put(Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }
        checkNotNull(insert(Events.CONTENT_URI, values))
    }

    fun rename(event: Uri, title: String) {
        change { update(event, ContentValues().apply { put(Events.TITLE, title) }, null, null) }
    }

    private fun <T> change(change: ContentResolver.() -> T): T {
        phone.adoptShellPermissionIdentity(READ_CALENDAR, WRITE_CALENDAR)
        try {
            return instrumentation.targetContext.contentResolver.change()
        } finally {
            phone.dropShellPermissionIdentity()
        }
    }

    private companion object {
        const val MINUTE_MS = 60_000L
        const val HALF_HOUR_MS = 30 * MINUTE_MS

        /** Only an account may add a calendar, or somebody who says to be one. */
        val CALENDARS: Uri = Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME, ACCOUNT)
            .appendQueryParameter(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            .build()
    }
}
