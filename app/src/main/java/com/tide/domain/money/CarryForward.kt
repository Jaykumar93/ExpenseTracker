package com.tide.domain.money

/**
 * Rolling daily allowance. Money you did not spend yesterday is added to today, and money you overspent is
 * taken off today. Only whole, finished days count; today's own spending is handled by the normal gauge.
 */
object CarryForward {
    /**
     * What earlier days leave for today: the sum of (allowance minus spent) over [closedDaysSpentPaise], one entry
     * per finished day in the period. Positive means you are ahead, negative means you overspent.
     */
    fun carry(dailyAllowancePaise: Long, closedDaysSpentPaise: List<Long>): Long =
        closedDaysSpentPaise.sumOf { dailyAllowancePaise - it }

    /** Today's allowance with the carry applied. Can be below zero after a big overspend. */
    fun todayAllowance(dailyAllowancePaise: Long, carryPaise: Long): Long = dailyAllowancePaise + carryPaise
}
