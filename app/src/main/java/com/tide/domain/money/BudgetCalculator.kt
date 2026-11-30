package com.tide.domain.money

import java.time.Instant
import java.time.ZoneId
import kotlin.math.max

data class MonthStats(
    val spentPaise: Long,
    /** Never negative. */
    val leftPaise: Long,
    /** 0..1, share of the monthly budget spent. */
    val progress: Float,
    /** 0..1, share of the month gone. */
    val elapsedFraction: Float,
    val daysLeft: Int,
    val perDayPaise: Long,
)

enum class CategoryState { ON_TRACK, CLOSE, OVER }

object BudgetCalculator {
    fun month(
        spentMonthPaise: Long,
        monthBudgetPaise: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): MonthStats {
        val t = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val length = t.toLocalDate().lengthOfMonth()
        val day = t.dayOfMonth
        val dayFraction = (t.hour + t.minute / 60.0) / 24.0
        val elapsed = ((day - 1 + dayFraction) / length).coerceIn(0.0, 1.0)
        val daysLeft = length - day
        val left = max(monthBudgetPaise - spentMonthPaise, 0L)
        val progress = if (monthBudgetPaise > 0) (spentMonthPaise.toDouble() / monthBudgetPaise).coerceIn(0.0, 1.0) else 0.0
        return MonthStats(
            spentPaise = spentMonthPaise,
            leftPaise = left,
            progress = progress.toFloat(),
            elapsedFraction = elapsed.toFloat(),
            daysLeft = daysLeft,
            perDayPaise = left / max(daysLeft, 1),
        )
    }

    fun category(spentPaise: Long, limitPaise: Long, warnPercent: Int = 80): CategoryState {
        if (limitPaise <= 0) return CategoryState.ON_TRACK
        return when {
            spentPaise > limitPaise -> CategoryState.OVER
            spentPaise * 100 >= limitPaise * warnPercent -> CategoryState.CLOSE
            else -> CategoryState.ON_TRACK
        }
    }
}
