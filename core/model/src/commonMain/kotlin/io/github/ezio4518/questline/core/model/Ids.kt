package io.github.ezio4518.questline.core.model

import kotlin.jvm.JvmInline

@JvmInline
value class TaskId(val value: String) {
    init {
        require(value.isNotBlank()) { "A task id can't be blank" }
    }
}

@JvmInline
value class PushEventId(val value: String) {
    init {
        require(value.isNotBlank()) { "A push event id can't be blank" }
    }
}

@JvmInline
value class ChecklistItemId(val value: String) {
    init {
        require(value.isNotBlank()) { "A checklist item id can't be blank" }
    }
}

/** Google Calendar's own id for an event. */
@JvmInline
value class EventId(val value: String) {
    init {
        require(value.isNotBlank()) { "An event id can't be blank" }
    }
}

@JvmInline
value class CalendarId(val value: String) {
    init {
        require(value.isNotBlank()) { "A calendar id can't be blank" }
    }
}
