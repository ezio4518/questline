package io.github.ezio4518.questline.system

import android.database.Cursor
import android.provider.CalendarContract.Calendars
import io.github.ezio4518.questline.core.model.CalendarId
import io.github.ezio4518.questline.core.model.CalendarInfo

/**
 * @property rowId is different on every phone. The id in [info] is made of names, so the choice of
 * the user is still right after a move to a new phone.
 */
internal class StoredCalendar(val rowId: Long, val info: CalendarInfo) {
    companion object {
        val COLUMNS = arrayOf(
            Calendars._ID,
            Calendars.CALENDAR_DISPLAY_NAME,
            Calendars.ACCOUNT_NAME,
            Calendars.OWNER_ACCOUNT
        )
    }
}

internal fun Cursor.toStoredCalendar(): StoredCalendar {
    val name = text(Calendars.CALENDAR_DISPLAY_NAME)
    val account = text(Calendars.ACCOUNT_NAME)
    val owner = text(Calendars.OWNER_ACCOUNT).ifBlank { name }
    val info = CalendarInfo(
        id = CalendarId("$account/$owner"),
        name = name.ifBlank { account },
        account = account,
        isMain = owner == account
    )
    return StoredCalendar(number(Calendars._ID), info)
}
