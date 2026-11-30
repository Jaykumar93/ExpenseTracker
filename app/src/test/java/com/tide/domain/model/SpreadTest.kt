package com.tide.domain.model

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpreadTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun ms(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun txn(amount: Long, paid: LocalDate, choice: SpreadChoice, share: Long? = null): Txn {
        val spread = choice.resolve(ms(paid) + 3_600_000L, zone)
        return Txn(
            id = 1, amountPaise = amount, direction = Direction.DEBIT, merchant = "Broadband", rawMerchant = "BROADBAND",
            category = "Bills", guessCategory = null, confidence = 100, status = TxnStatus.OK, taggedBy = TaggedBy.USER,
            occurredAt = ms(paid) + 3_600_000L, accountTail = null, refNo = null, payMode = PayMode.UPI, note = "",
            excludeFromAllowance = false, hasSms = false, hasNotification = false, originalText = null,
            sharePaise = share, spreadStartMillis = spread?.first ?: 0L, spreadDays = spread?.second ?: 1,
        )
    }

    @Test fun aPaymentThatIsNotSpreadCountsOnItsDayOnly() {
        val t = txn(124_000, LocalDate.of(2026, 12, 12), SpreadChoice.NONE)
        assertEquals(124_000L, t.countedIn(ms(LocalDate.of(2026, 12, 12)), ms(LocalDate.of(2026, 12, 13)), zone))
        assertEquals(0L, t.countedIn(ms(LocalDate.of(2026, 12, 13)), ms(LocalDate.of(2026, 12, 14)), zone))
    }

    @Test fun aMonthlyBillIsSplitAcrossEveryDayOfTheMonth() {
        val t = txn(310_000, LocalDate.of(2026, 12, 12), SpreadChoice.THIS_MONTH) // 31 days
        assertEquals(10_000L, t.countedIn(ms(LocalDate.of(2026, 12, 5)), ms(LocalDate.of(2026, 12, 6)), zone))
        assertEquals(10_000L, t.countedIn(ms(LocalDate.of(2026, 12, 12)), ms(LocalDate.of(2026, 12, 13)), zone))
        assertEquals(310_000L, t.countedIn(ms(LocalDate.of(2026, 12, 1)), ms(LocalDate.of(2027, 1, 1)), zone))
        assertEquals(0L, t.countedIn(ms(LocalDate.of(2027, 1, 1)), ms(LocalDate.of(2027, 2, 1)), zone))
    }

    @Test fun nextThirtyDaysCrossingAMonthEndSplitsBetweenTheMonths() {
        val t = txn(300_000, LocalDate.of(2026, 12, 20), SpreadChoice.NEXT_30)
        val december = t.countedIn(ms(LocalDate.of(2026, 12, 1)), ms(LocalDate.of(2027, 1, 1)), zone)
        val january = t.countedIn(ms(LocalDate.of(2027, 1, 1)), ms(LocalDate.of(2027, 2, 1)), zone)
        assertEquals(120_000L, december) // 12 days: 20 to 31 December
        assertEquals(180_000L, january) // 18 days
        assertEquals(300_000L, december + january)
    }

    @Test fun leftoverPaiseGoToTheEarliestDaysAndTheTotalIsExact() {
        val start = LocalDate.of(2026, 12, 1)
        val parts = (0 until 3).map { Spread.portion(100, start, 3, start.plusDays(it.toLong()), start.plusDays(it + 1L)) }
        assertEquals(listOf(34L, 33L, 33L), parts)
        assertEquals(100L, Spread.portion(100, start, 3, start, start.plusDays(3)))
    }

    @Test fun spreadUsesYourShareWhenTheBillWasSplit() {
        val t = txn(400_000, LocalDate.of(2026, 12, 12), SpreadChoice.THIS_MONTH, share = 124_000) // your share 1,240 over 31 days
        assertEquals(4_000L, t.countedIn(ms(LocalDate.of(2026, 12, 20)), ms(LocalDate.of(2026, 12, 21)), zone))
    }

    @Test fun choicesRoundTripThroughASavedPayment() {
        val paid = ms(LocalDate.of(2026, 12, 12)) + 3_600_000L
        for (c in SpreadChoice.entries) {
            val r = c.resolve(paid, zone)
            assertEquals(c, SpreadChoice.of(paid, r?.first ?: 0L, r?.second ?: 1, zone))
        }
        assertNull(SpreadChoice.NONE.resolve(paid, zone))
    }

    @Test fun perDayIsTheRoundedDownShare() {
        assertEquals(40_000L, Spread.perDay(1_240_000, 31))
        assertEquals(500L, Spread.perDay(500, 1))
    }
}
