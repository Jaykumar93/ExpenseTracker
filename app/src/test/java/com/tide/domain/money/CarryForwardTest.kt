package com.tide.domain.money

import org.junit.Assert.assertEquals
import org.junit.Test

class CarryForwardTest {
    private val allowance = 100_000L // 1,000 rupees

    @Test fun underspendIsAddedToNextDay() {
        val carry = CarryForward.carry(allowance, listOf(70_000L))
        assertEquals(30_000L, carry)
        assertEquals(130_000L, CarryForward.todayAllowance(allowance, carry))
    }

    @Test fun overspendIsTakenOffNextDay() {
        val carry = CarryForward.carry(allowance, listOf(130_000L))
        assertEquals(-30_000L, carry)
        assertEquals(70_000L, CarryForward.todayAllowance(allowance, carry))
    }

    @Test fun daysCancelOut() {
        val carry = CarryForward.carry(allowance, listOf(70_000L, 130_000L, 100_000L))
        assertEquals(0L, carry)
    }

    @Test fun noClosedDaysMeansNoCarry() {
        assertEquals(0L, CarryForward.carry(allowance, emptyList()))
        assertEquals(allowance, CarryForward.todayAllowance(allowance, 0L))
    }

    @Test fun bigOverspendCanMakeTodayNegative() {
        val carry = CarryForward.carry(allowance, listOf(500_000L))
        assertEquals(-300_000L, CarryForward.todayAllowance(allowance, carry))
    }
}
