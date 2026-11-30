package com.tide.domain.money

import com.tide.domain.model.Money
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max

enum class PaceStatus { UNDER, ON, OVER }

data class DayStats(
    val spentPaise: Long,
    val leftPaise: Long,
    /** 0..1, how full the water is (left / budget). */
    val level: Float,
    /** 0..1, where the dashed pace line sits (1 minus the share of waking hours elapsed). */
    val paceLevel: Float,
    val status: PaceStatus,
    /** For example "₹153 under your pace". */
    val paceText: String,
    val expectedPaise: Long,
)

object PaceCalculator {
    /** Within this much of the expected spend counts as "on pace" (25 rupees). */
    const val TOLERANCE_PAISE = 2_500L

    fun day(
        spentTodayPaise: Long,
        dayBudgetPaise: Long,
        nowMillis: Long,
        wakeStartHour: Int,
        wakeEndHour: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): DayStats {
        val t = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val hours = t.hour + t.minute / 60.0 + t.second / 3600.0
        val span = (wakeEndHour - wakeStartHour).coerceAtLeast(1).toDouble()
        val elapsed = ((hours - wakeStartHour) / span).coerceIn(0.0, 1.0)

        val expected = Math.round(elapsed * dayBudgetPaise)
        val left = max(dayBudgetPaise - spentTodayPaise, 0L)
        val level = if (dayBudgetPaise > 0) (left.toDouble() / dayBudgetPaise).coerceIn(0.0, 1.0) else 0.0
        val diff = expected - spentTodayPaise

        val status = when {
            diff > TOLERANCE_PAISE -> PaceStatus.UNDER
            diff < -TOLERANCE_PAISE -> PaceStatus.OVER
            else -> PaceStatus.ON
        }
        val text = when {
            spentTodayPaise == 0L -> "A fresh day"
            status == PaceStatus.UNDER -> "${wholeRupees(diff)} under your pace"
            status == PaceStatus.OVER -> "${wholeRupees(-diff)} over your pace"
            else -> "Right on pace"
        }
        return DayStats(
            spentPaise = spentTodayPaise,
            leftPaise = left,
            level = level.toFloat(),
            paceLevel = (1.0 - elapsed).toFloat(),
            status = status,
            paceText = text,
            expectedPaise = expected,
        )
    }

    private fun wholeRupees(paise: Long): String = Money.format(Math.round(paise / 100.0) * 100L)
}
