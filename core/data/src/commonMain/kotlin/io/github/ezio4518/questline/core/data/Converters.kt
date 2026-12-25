package io.github.ezio4518.questline.core.data

import androidx.room3.ColumnTypeConverter
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** SQLite has no dates. Days are text such as `2026-12-25`, which sorts by day. */
internal object Converters {
    @ColumnTypeConverter
    fun fromDate(date: LocalDate?): String? = date?.toString()

    @ColumnTypeConverter
    fun toDate(text: String?): LocalDate? = text?.let(LocalDate::parse)

    @ColumnTypeConverter
    fun fromTime(time: LocalTime?): String? = time?.toString()

    @ColumnTypeConverter
    fun toTime(text: String?): LocalTime? = text?.let(LocalTime::parse)

    @ColumnTypeConverter
    fun fromInstant(instant: Instant?): Long? = instant?.toEpochMilliseconds()

    @ColumnTypeConverter
    fun toInstant(millis: Long?): Instant? = millis?.let(Instant::fromEpochMilliseconds)
}
