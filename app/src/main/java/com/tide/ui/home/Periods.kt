package com.tide.ui.home

import com.tide.ui.design.formatDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Date helpers shared by the main screens. */
object Periods {
    fun zone(): ZoneId = ZoneId.systemDefault()

    fun toDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone()).toLocalDate()

    fun startOf(date: LocalDate): Long = date.atStartOfDay(zone()).toInstant().toEpochMilli()

    fun startOfDay(millis: Long): Long = startOf(toDate(millis))

    fun startOfMonth(millis: Long): Long = startOf(toDate(millis).withDayOfMonth(1))

    /** "Today", "Yesterday", or a short date such as "Sat 21 Nov". */
    fun relativeDay(millis: Long, now: Long = System.currentTimeMillis()): String {
        val d = toDate(millis)
        val t = toDate(now)
        return when {
            d == t -> "Today"
            d == t.minusDays(1) -> "Yesterday"
            else -> formatDay(millis)
        }
    }

    fun greeting(now: Long = System.currentTimeMillis()): String {
        val hour = Instant.ofEpochMilli(now).atZone(zone()).hour
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    /** "Monday, 23 Nov". */
    fun dateLine(now: Long = System.currentTimeMillis()): String =
        DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault()).format(Instant.ofEpochMilli(now).atZone(zone()))

    /** "November". */
    fun monthName(now: Long = System.currentTimeMillis()): String =
        toDate(now).month.getDisplayName(TextStyle.FULL, Locale.getDefault())

    /** One-letter weekday label for a date, for example "M". */
    fun narrowDay(date: LocalDate): String = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())

    /** "1 pm" style label for an hour 0..23. */
    fun hourLabel(hour: Int): String {
        val h = ((hour % 24) + 24) % 24
        val suffix = if (h < 12) "am" else "pm"
        val twelve = if (h % 12 == 0) 12 else h % 12
        return "$twelve $suffix"
    }
}
