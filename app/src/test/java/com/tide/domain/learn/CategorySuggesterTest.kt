package com.tide.domain.learn

import com.tide.domain.TestTime
import com.tide.domain.model.MerchantRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategorySuggesterTest {
    private val suggester = CategorySuggester(MerchantNormalizer())
    private val zone = TestTime.ZONE

    // Monday 23 Nov 2026, 13:10 in Kolkata.
    private val now = TestTime.at(2026, 11, 23, 13, 10)

    private fun sample(merchant: String, category: String, daysAgo: Int, hour: Int = 13, amountRupees: Long = 150): Sample {
        val day = now - daysAgo * TestTime.DAY_MS
        return Sample(merchant, category, day - (13 - hour) * 3_600_000L, amountRupees * 100)
    }

    @Test fun merchantRuleWinsOverEverything() {
        val rules = listOf(MerchantRule("Swiggy", "Fun", listOf("SWIGGY*8812")))
        val s = suggester.suggest("SWIGGY*8812", 14_200, now, rules, emptyList(), zone)!!
        assertEquals("Fun", s.category)
        assertEquals(98, s.confidence)
    }

    @Test fun ruleMatchesThroughAlias() {
        val rules = listOf(MerchantRule("Local Kirana", "Groceries", listOf("RAMESH KIRANA STORE")))
        val s = suggester.suggest("RAMESH KIRANA", 5_000, now, rules, emptyList(), zone)
        // "ramesh kirana" is the normalized form of both the alias and the raw text.
        assertNotNull(s)
        assertEquals("Groceries", s!!.category)
    }

    @Test fun seedDictionaryGivesFirstTimeGuess() {
        val s = suggester.suggest("ZOMATO ORDER", 31_000, now, emptyList(), emptyList(), zone)!!
        assertEquals("Food", s.category)
        assertEquals(80, s.confidence)
    }

    @Test fun ownHistoryBeatsSeedAndIsConfident() {
        val history = (1..5).map { sample("Local Kirana", "Groceries", it, amountRupees = 300) }
        val s = suggester.suggest("Local Kirana", 30_000, now, emptyList(), history, zone)!!
        assertEquals("Groceries", s.category)
        assertTrue("confidence was ${s.confidence}", s.confidence >= 88)
    }

    @Test fun mixedHistoryLowersConfidence() {
        // Evening samples, so the lunchtime habit match cannot compete with merchant history.
        val history = (1..3).map { sample("Corner Store", "Food", it, hour = 20) } +
            (4..5).map { sample("Corner Store", "Groceries", it, hour = 20) }
        val s = suggester.suggest("Corner Store", 15_000, now, emptyList(), history, zone)!!
        assertEquals("Food", s.category)
        assertTrue("confidence was ${s.confidence}", s.confidence in 50..70)
    }

    @Test fun habitMatchFindsWeekdayLunch() {
        // Eight weekday lunches at different places, all Food, around 13:00 and 150 rupees.
        val history = (1..8).map { sample("Place $it", "Food", daysAgo = it + (it / 5) * 2, hour = 13, amountRupees = (140 + it).toLong()) }
        val s = suggester.suggest("Brand New Cafe", 14_000, now, emptyList(), history, zone)!!
        assertEquals("Food", s.category)
        assertEquals("Weekday lunch", s.habitName)
        assertEquals("You usually pay for lunch around now.", s.reason)
        assertTrue("confidence was ${s.confidence}", s.confidence in 80..92)
    }

    @Test fun noDataGivesNothing() {
        assertNull(suggester.suggest("Mystery Shop", 5_000, now, emptyList(), emptyList(), zone))
    }

    @Test fun blankMerchantStillUsesHabits() {
        val history = (1..6).map { sample("Place $it", "Food", daysAgo = it, hour = 13) }
        val s = suggester.suggest(null, 15_000, now, emptyList(), history, zone)
        assertNotNull(s)
        assertEquals("Food", s!!.category)
    }

    @Test fun oldHistoryCountsForLessThanRecent() {
        val old = (1..4).map { sample("Corner Store", "Groceries", 400 + it) }
        val recent = (1..2).map { sample("Corner Store", "Food", it) }
        val s = suggester.suggest("Corner Store", 15_000, now, emptyList(), old + recent, zone)!!
        assertEquals("Food", s.category)
    }

    @Test fun bayesNeverCrashesAndReturnsKnownCategory() {
        val history = (1..12).map {
            sample("Shop $it", if (it % 2 == 0) "Food" else "Transport", it, hour = if (it % 2 == 0) 13 else 9)
        }
        val s = suggester.suggest("Unseen Place", 15_000, now, emptyList(), history, zone)
        assertTrue(s == null || s.category in setOf("Food", "Transport"))
    }
}
