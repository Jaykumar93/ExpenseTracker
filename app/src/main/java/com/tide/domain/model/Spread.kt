package com.tide.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** How many days a payment covers. A bill for the whole month is spread, so it does not land on one day. */
enum class SpreadChoice(val label: String) {
    NONE("Just this day"),
    THIS_MONTH("This month"),
    NEXT_7("Next 7 days"),
    NEXT_15("Next 15 days"),
    NEXT_30("Next 30 days"),
    ;

    /** Start of the first covered day (epoch ms) and the number of days, or null for a single day. */
    fun resolve(paidAt: Long, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Int>? {
        val paid = Instant.ofEpochMilli(paidAt).atZone(zone).toLocalDate()
        return when (this) {
            NONE -> null
            THIS_MONTH -> {
                val first = paid.withDayOfMonth(1)
                first.atStartOfDay(zone).toInstant().toEpochMilli() to first.lengthOfMonth()
            }
            NEXT_7 -> paid.atStartOfDay(zone).toInstant().toEpochMilli() to 7
            NEXT_15 -> paid.atStartOfDay(zone).toInstant().toEpochMilli() to 15
            NEXT_30 -> paid.atStartOfDay(zone).toInstant().toEpochMilli() to 30
        }
    }

    companion object {
        /** Which choice a saved payment corresponds to, for showing it again on the payment screen. */
        fun of(paidAt: Long, spreadStart: Long, spreadDays: Int, zone: ZoneId = ZoneId.systemDefault()): SpreadChoice =
            entries.firstOrNull { it != NONE && it.resolve(paidAt, zone) == spreadStart to spreadDays } ?: NONE
    }
}

object Spread {
    const val MAX_DAYS = 366

    /** What one day costs when [totalPaise] covers [days] days (rounded down; the first days carry the rest). */
    fun perDay(totalPaise: Long, days: Int): Long = if (days <= 1) totalPaise else totalPaise / days

    /**
     * The part of [totalPaise], spread evenly over [days] days starting on [startDay], that falls on the days
     * from [fromDay] up to but not including [toDay]. The leftover paise go to the earliest days, so the
     * parts always add back up to the total.
     */
    fun portion(totalPaise: Long, startDay: LocalDate, days: Int, fromDay: LocalDate, toDay: LocalDate): Long {
        if (days <= 1 || totalPaise <= 0) return 0L
        val endDay = startDay.plusDays(days.toLong())
        val overlapStart = if (fromDay.isAfter(startDay)) fromDay else startDay
        val overlapEnd = if (toDay.isBefore(endDay)) toDay else endDay
        val n = ChronoUnit.DAYS.between(overlapStart, overlapEnd).toInt()
        if (n <= 0) return 0L
        val firstIndex = ChronoUnit.DAYS.between(startDay, overlapStart).toInt()
        val base = totalPaise / days
        val rem = (totalPaise % days).toInt()
        val extra = (minOf(rem, firstIndex + n) - minOf(rem, firstIndex)).coerceAtLeast(0)
        return base * n + extra
    }
}

/**
 * The part of what this payment cost you that belongs to the period [from, to) (epoch ms, at day boundaries).
 * A normal payment counts in full on the day it was paid. A spread payment counts a slice for each covered day.
 */
fun Txn.countedIn(from: Long, to: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
    if (spreadDays <= 1) return if (occurredAt in from until to) myPaise else 0L
    fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    return Spread.portion(myPaise, day(spreadStartMillis), spreadDays, day(from), day(to))
}
