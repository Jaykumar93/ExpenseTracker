package com.tide.domain.learn

import com.tide.domain.TestTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitMinerTest {
    private val miner = HabitMiner(MerchantNormalizer())
    private val zone = TestTime.ZONE

    // Weekdays in November 2026: 2 to 6 and 9 to 13.
    private val weekdayDates = listOf(2, 3, 4, 5, 6, 9, 10, 11, 12, 13)

    private fun lunch(day: Int, minute: Int, rupees: Int, merchant: String = "Cafe $day") =
        Sample(merchant, "Food", TestTime.at(2026, 11, day, 13, minute), rupees * 100L)

    @Test fun findsWeekdayLunchHabit() {
        val history = weekdayDates.mapIndexed { i, d -> lunch(d, (i * 3) % 30, 100L + i * 8) }
        val habits = miner.mineHabits(history, zone)
        assertEquals(1, habits.size)
        val h = habits.single()
        assertEquals("Weekday lunch", h.name)
        assertEquals("Food", h.category)
        assertEquals(setOf(1, 2, 3, 4, 5), h.weekdays)
        assertEquals(10, h.support)
        assertEquals(98, h.confidence)
        assertTrue(h.startHour in 12..13)
        assertTrue(h.endHour in 13..14)
        assertEquals(10, h.sampleHours.size)
        assertTrue(h.active)
        assertTrue(h.minPaise in 10_000L..11_000L)
    }

    @Test fun tooFewSamplesGivesNoHabit() {
        val history = weekdayDates.take(5).map { lunch(it, 10, 150) }
        assertTrue(miner.mineHabits(history, zone).isEmpty())
    }

    @Test fun mixedCategoriesBelowShareGiveNoHabit() {
        val history = weekdayDates.mapIndexed { i, d ->
            Sample("Place $i", if (i % 2 == 0) "Food" else "Groceries", TestTime.at(2026, 11, d, 13, 5), 15_000)
        }
        assertTrue(miner.mineHabits(history, zone).isEmpty())
    }

    @Test fun findsMonthlyRecurringBill() {
        val history = listOf(
            Sample("NETFLIX.COM", "Bills", TestTime.at(2026, 9, 18, 8, 2), 64_900),
            Sample("Netflix", "Bills", TestTime.at(2026, 10, 18, 8, 2), 64_900),
            Sample("NETFLIX.COM", "Bills", TestTime.at(2026, 11, 18, 8, 2), 64_900),
        )
        val r = miner.findRecurring(history, zone)
        assertEquals(1, r.size)
        assertEquals("Netflix", r[0].merchant)
        assertEquals(64_900L, r[0].amountPaise)
        assertEquals(18, r[0].dayOfMonth)
        assertEquals("Bills", r[0].category)
        assertEquals(3, r[0].occurrences)
    }

    @Test fun varyingAmountsAreNotRecurring() {
        val history = listOf(
            Sample("Electricity", "Bills", TestTime.at(2026, 9, 5), 90_000),
            Sample("Electricity", "Bills", TestTime.at(2026, 10, 5), 140_000),
            Sample("Electricity", "Bills", TestTime.at(2026, 11, 5), 60_000),
        )
        assertTrue(miner.findRecurring(history, zone).isEmpty())
    }

    @Test fun irregularGapsAreNotRecurring() {
        val history = listOf(
            Sample("Gym", "Health", TestTime.at(2026, 9, 5), 100_000),
            Sample("Gym", "Health", TestTime.at(2026, 9, 20), 100_000),
            Sample("Gym", "Health", TestTime.at(2026, 11, 5), 100_000),
        )
        assertTrue(miner.findRecurring(history, zone).isEmpty())
    }

    @Test fun twoOccurrencesAreNotEnough() {
        val history = listOf(
            Sample("Netflix", "Bills", TestTime.at(2026, 10, 18), 64_900),
            Sample("Netflix", "Bills", TestTime.at(2026, 11, 18), 64_900),
        )
        assertTrue(miner.findRecurring(history, zone).isEmpty())
    }
}
