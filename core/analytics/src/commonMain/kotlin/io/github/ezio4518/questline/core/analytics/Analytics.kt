package io.github.ezio4518.questline.core.analytics

/** Port for product analytics. Each app says where the events go. */
fun interface Analytics {
    fun track(event: AnalyticsEvent)
}

/**
 * Something that happened, for the numbers in `docs/observability.md`. Only this module can make
 * one, and [Properties] takes no text, so a title or a note can never be in it.
 *
 * @property name such as `task_pushed`.
 */
class AnalyticsEvent internal constructor(name: EventName, properties: Properties.() -> Unit = {}) {
    val name: String = name.name.lowercase()
    val properties: Map<String, Any> = Properties().apply(properties).toMap()

    override fun toString(): String = "$name $properties"
}

/** The names of section 10 of the product spec, and `day_closed`. */
internal enum class EventName {
    TASK_CREATED,
    TASK_COMPLETED,
    TASK_PUSHED,
    FINAL_BOSS_RESOLVED,
    TASK_REORDERED,
    CLEAN_SWEEP,
    DAY_CLOSED,
    RITUAL_COMPLETED,
    CATCHUP_SHOWN,
    WORDING_MODE_CHANGED,
    PANEL_OPENED,
    PANEL_HEALTH_ISSUE,
    PERMISSION_RESULT,
    CALENDAR_CONNECTED,
    NOTICE_SENT,
    NOTICE_OPENED,
    NOTICE_CAPPED,
    ONBOARDING_STEP
}

internal enum class Property {
    SURFACE,
    TIER,
    PARSED_TOKENS_COUNT,
    OUTCOME,
    PUSH_COUNT,
    PUSH_COUNT_AFTER,
    CHOICE,
    CROSSED_DIVIDER,
    MAIN_COUNT,
    MAIN_TOTAL,
    MAIN_DONE,
    MODE,
    TIME_TO_FIRST_ACTION_MS,
    CLOSED_WITHOUT_ACTION,
    REASON,
    DEVICE_BRAND,
    PERMISSION,
    GRANTED,
    STATE,
    CALENDARS_COUNT,
    RITUAL,
    DURATION_S,
    KIND,
    DAYS_MISSED,
    ITEMS_COUNT,
    STEP,
    ACTION
}

/** There is no overload for text on purpose. */
class Properties internal constructor() {
    private val values = linkedMapOf<String, Any>()

    internal fun put(name: Property, value: Int) {
        values[name.name.lowercase()] = value
    }

    internal fun put(name: Property, value: Boolean) {
        values[name.name.lowercase()] = value
    }

    internal fun put(name: Property, value: Enum<*>) {
        values[name.name.lowercase()] = value.name.lowercase()
    }

    internal fun toMap(): Map<String, Any> = values.toMap()
}
