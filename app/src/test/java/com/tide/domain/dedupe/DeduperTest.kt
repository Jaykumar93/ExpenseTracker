package com.tide.domain.dedupe

import com.tide.domain.TestTime
import com.tide.domain.model.Direction
import com.tide.domain.model.PayMode
import com.tide.domain.model.Source
import com.tide.domain.parse.ParsedTxn
import org.junit.Assert.assertEquals
import org.junit.Test

class DeduperTest {
    private val deduper = Deduper()
    private val base = TestTime.at(2026, 11, 23, 13, 14)
    private val min = 60_000L

    private fun cand(
        source: Source,
        amount: Long = 20_000,
        dir: Direction = Direction.DEBIT,
        ref: String? = null,
        at: Long = base,
    ) = ParsedTxn(
        amountPaise = amount, direction = dir, merchantRaw = "X", accountTail = null, refNo = ref,
        occurredAt = at, payMode = PayMode.UPI, source = source, sourceKey = "k$at$source$ref",
        sender = "s", originalText = null,
    )

    private fun key(
        id: Long,
        amount: Long = 20_000,
        dir: Direction = Direction.DEBIT,
        ref: String? = null,
        sms: Boolean = false,
        notif: Boolean = false,
        at: Long = base,
    ) = TxnKey(id, amount, dir, ref, sms, notif, at)

    private fun pair(id: Long) = MatchResult.Pair(id)

    @Test fun sameRefPairsEvenWhenSmsSlotIsFull() {
        val r = deduper.match(cand(Source.SMS, ref = "619482330"), listOf(key(1, ref = "619482330", sms = true)))
        assertEquals(pair(1), r)
    }

    @Test fun refMatchIgnoresCase() {
        val r = deduper.match(cand(Source.SMS, ref = "abc123456"), listOf(key(1, ref = "ABC123456", sms = true)))
        assertEquals(pair(1), r)
    }

    @Test fun smsThenNotificationWithinWindowPairs() {
        val r = deduper.match(cand(Source.NOTIFICATION, at = base + 5 * min), listOf(key(1, ref = "R1", sms = true)))
        assertEquals(pair(1), r)
    }

    @Test fun notificationThenSmsPairs() {
        val r = deduper.match(cand(Source.SMS, ref = "R1", at = base + 2 * min), listOf(key(1, notif = true)))
        assertEquals(pair(1), r)
    }

    @Test fun outsideTenMinutesIsNew() {
        val r = deduper.match(cand(Source.NOTIFICATION, at = base + 11 * min), listOf(key(1, ref = "R1", sms = true)))
        assertEquals(MatchResult.New, r)
    }

    @Test fun exactlyTenMinutesStillPairs() {
        val r = deduper.match(cand(Source.NOTIFICATION, at = base + 10 * min), listOf(key(1, ref = "R1", sms = true)))
        assertEquals(pair(1), r)
    }

    @Test fun twoRealIdenticalPaymentsStayTwo() {
        val first = key(1, ref = "R1", sms = true)
        val r = deduper.match(cand(Source.SMS, ref = "R2", at = base + 3 * min), listOf(first))
        assertEquals(MatchResult.New, r)
    }

    @Test fun completePairDoesNotAbsorbAThirdMessage() {
        val done = key(1, ref = "R1", sms = true, notif = true)
        val r = deduper.match(cand(Source.NOTIFICATION, at = base + 2 * min), listOf(done))
        assertEquals(MatchResult.New, r)
    }

    @Test fun conflictingRefsDoNotPairEvenWithFreeSlot() {
        val r = deduper.match(cand(Source.SMS, ref = "B", at = base + min), listOf(key(1, ref = "A", notif = true)))
        assertEquals(MatchResult.New, r)
    }

    @Test fun differentAmountIsNew() {
        val r = deduper.match(cand(Source.NOTIFICATION, amount = 20_100), listOf(key(1, ref = "R1", sms = true)))
        assertEquals(MatchResult.New, r)
    }

    @Test fun creditAndDebitOfSameAmountAreNotPaired() {
        val r = deduper.match(cand(Source.NOTIFICATION, dir = Direction.CREDIT), listOf(key(1, ref = "R1", sms = true)))
        assertEquals(MatchResult.New, r)
    }

    @Test fun manualEntriesNeverPair() {
        val r = deduper.match(cand(Source.MANUAL), listOf(key(1, sms = true)))
        assertEquals(MatchResult.New, r)
    }

    @Test fun closestInTimeWins() {
        val far = key(1, sms = true, at = base - 8 * min)
        val near = key(2, sms = true, at = base - 1 * min)
        assertEquals(pair(2), deduper.match(cand(Source.NOTIFICATION), listOf(far, near)))
    }

    @Test fun sameRefButDifferentAmountIsNotTheSameTransaction() {
        val r = deduper.match(cand(Source.SMS, amount = 30_000, ref = "R1"), listOf(key(1, ref = "R1", sms = true)))
        assertEquals(MatchResult.New, r)
    }

    @Test fun emptyHistoryIsNew() {
        assertEquals(MatchResult.New, deduper.match(cand(Source.SMS, ref = "R1"), emptyList()))
    }
}
