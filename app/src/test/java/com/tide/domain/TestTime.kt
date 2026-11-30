package com.tide.domain

import java.time.LocalDateTime
import java.time.ZoneId

/** Deterministic time helpers for tests. All tests use Asia/Kolkata. */
object TestTime {
    val ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    const val DAY_MS = 86_400_000L

    fun at(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0, second: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute, second).atZone(ZONE).toInstant().toEpochMilli()
}
