package com.tide.domain.money

import com.tide.domain.TestTime
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyMathTest {
    private val zone = TestTime.ZONE

    // 13:14:24 is exactly 39 percent of the way through a 7:00 to 23:00 day.
    private val afternoon = TestTime.at(2026, 11, 23, 13, 14, 24)

    private fun day(spent: Long, now: Long = afternoon) = PaceCalculator.day(spent, 170_000, now, 7, 23, zone)

    @Test fun contractExampleUnderPace() {
        val d = day(51_000)
        assertEquals(119_000L, d.leftPaise)
        assertEquals(0.7f, d.level, 0.001f)
        assertEquals(0.61f, d.paceLevel, 0.001f)
        assertEquals(66_300L, d.expectedPaise)
        assertEquals(PaceStatus.UNDER, d.status)
        assertEquals("₹153 under your pace", d.paceText)
    }

    @Test fun afterTheLunchPaymentIsRightOnPace() {
        val d = day(51_000 + 14_200)
        assertEquals(104_800L, d.leftPaise)
        assertEquals(PaceStatus.ON, d.status)
        assertEquals("Right on pace", d.paceText)
    }

    @Test fun overPace() {
        val d = day(120_000)
        assertEquals(PaceStatus.OVER, d.status)
        assertEquals("₹537 over your pace", d.paceText)
    }

    @Test fun nothingSpentIsAFreshDay() {
        val d = day(0)
        assertEquals("A fresh day", d.paceText)
        assertEquals(1.0f, d.level, 0.0001f)
    }

    @Test fun beforeWakingHoursPaceLineIsAtTheTop() {
        val d = day(0, TestTime.at(2026, 11, 23, 5, 0))
        assertEquals(1.0f, d.paceLevel, 0.0001f)
        assertEquals(0L, d.expectedPaise)
    }

    @Test fun afterWakingHoursPaceLineIsAtTheBottom() {
        val d = day(100_000, TestTime.at(2026, 11, 23, 23, 30))
        assertEquals(0.0f, d.paceLevel, 0.0001f)
        assertEquals(170_000L, d.expectedPaise)
    }

    @Test fun overspendingNeverMakesLevelNegative() {
        val d = day(300_000)
        assertEquals(0L, d.leftPaise)
        assertEquals(0.0f, d.level, 0.0001f)
    }

    @Test fun zeroBudgetIsSafe() {
        val d = PaceCalculator.day(5_000, 0, afternoon, 7, 23, zone)
        assertEquals(0.0f, d.level, 0.0001f)
        assertEquals(0L, d.leftPaise)
    }

    @Test fun monthStats() {
        val m = BudgetCalculator.month(1_970_000, 3_400_000, TestTime.at(2026, 11, 23, 12, 0), zone)
        assertEquals(1_430_000L, m.leftPaise)
        assertEquals(7, m.daysLeft)
        assertEquals(0.5794f, m.progress, 0.001f)
        assertEquals(0.75f, m.elapsedFraction, 0.001f)
        assertEquals(204_285L, m.perDayPaise)
    }

    @Test fun monthLeftNeverNegative() {
        val m = BudgetCalculator.month(4_000_000, 3_400_000, TestTime.at(2026, 11, 29, 12, 0), zone)
        assertEquals(0L, m.leftPaise)
        assertEquals(1.0f, m.progress, 0.0001f)
        assertEquals(1, m.daysLeft)
    }

    @Test fun lastDayOfMonthHasZeroDaysLeftButSafeDivision() {
        val m = BudgetCalculator.month(1_000_000, 3_400_000, TestTime.at(2026, 11, 30, 9, 0), zone)
        assertEquals(0, m.daysLeft)
        assertEquals(2_400_000L, m.perDayPaise)
    }

    @Test fun categoryStates() {
        assertEquals(CategoryState.ON_TRACK, BudgetCalculator.category(400_000, 600_000))
        assertEquals(CategoryState.CLOSE, BudgetCalculator.category(480_000, 600_000))
        assertEquals(CategoryState.CLOSE, BudgetCalculator.category(600_000, 600_000))
        assertEquals(CategoryState.OVER, BudgetCalculator.category(619_000, 600_000))
        assertEquals(CategoryState.ON_TRACK, BudgetCalculator.category(50_000, 0))
    }

    @Test fun customWarnPercent() {
        assertEquals(CategoryState.ON_TRACK, BudgetCalculator.category(400_000, 600_000, 80))
        assertEquals(CategoryState.CLOSE, BudgetCalculator.category(400_000, 600_000, 60))
    }
}
