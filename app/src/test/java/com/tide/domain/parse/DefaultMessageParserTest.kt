package com.tide.domain.parse

import com.tide.domain.model.Direction
import com.tide.domain.model.PayMode
import com.tide.domain.model.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Synthetic, redacted fixtures only. Times are fixed so results are deterministic. */
class DefaultMessageParserTest {
    private val parser = DefaultMessageParser()
    private val t0 = 1_764_000_000_000L

    private fun sms(sender: String, body: String, at: Long = t0) = parser.parseSms(sender, body, at, null)

    private fun parsed(r: ParseResult): ParsedTxn {
        assertTrue("expected Parsed but was $r", r is ParseResult.Parsed)
        return (r as ParseResult.Parsed).txn
    }

    private fun assertIgnored(r: ParseResult, reason: String? = null) {
        assertTrue("expected Ignored but was $r", r is ParseResult.Ignored)
        if (reason != null) assertEquals(reason, (r as ParseResult.Ignored).reason)
    }

    @Test fun hdfcUpiDebit() {
        val p = parsed(sms("AX-HDFCBK-S", "HDFC Bank: Rs.200.00 debited from a/c XX4821 on 23-Nov-26 to METRO CARD via UPI. Ref 619482330. Not you? Call 18002586161"))
        assertEquals(20_000L, p.amountPaise)
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals("METRO CARD", p.merchantRaw)
        assertEquals("4821", p.accountTail)
        assertEquals("619482330", p.refNo)
        assertEquals(PayMode.UPI, p.payMode)
        assertEquals(Source.SMS, p.source)
        assertEquals(t0, p.occurredAt)
    }

    @Test fun hdfcSentStyle() {
        val p = parsed(sms("VM-HDFCBK", "Sent Rs.310.00 From HDFC Bank A/c *4821 To ZOMATO On 23/11/26 Ref 619488121 Not You? Call 18002586161"))
        assertEquals(31_000L, p.amountPaise)
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals("ZOMATO", p.merchantRaw)
        assertEquals("4821", p.accountTail)
        assertEquals("619488121", p.refNo)
    }

    @Test fun sbiAmountWithoutCurrencySign() {
        val p = parsed(sms("VM-SBIUPI", "Dear UPI user A/C X4821 debited by 880.0 on date 22Nov26 trf to BIGBASKET*PAY Refno 619033912. If not u? call 1800111109"))
        assertEquals(88_000L, p.amountPaise)
        assertEquals("BIGBASKET*PAY", p.merchantRaw)
        assertEquals("619033912", p.refNo)
        assertEquals("4821", p.accountTail)
    }

    @Test fun iciciMerchantBeforeCredited() {
        val p = parsed(sms("JD-ICICIB", "ICICI Bank Acct XX821 debited for Rs 649.00 on 22-Nov-26; NETFLIX.COM credited. UPI:618990210"))
        assertEquals(64_900L, p.amountPaise)
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals("NETFLIX.COM", p.merchantRaw)
        assertEquals("618990210", p.refNo)
        assertEquals("821", p.accountTail)
    }

    @Test fun axisUpiSlashFormat() {
        val p = parsed(sms("AD-AXISBK", "Rs.1299.00 debited from A/c no. XX6612 on 05-11-26 21:04:11 (UPI/P2M/618102331/CULT FIT). Axis Bank"))
        assertEquals(129_900L, p.amountPaise)
        assertEquals("CULT FIT", p.merchantRaw)
        assertEquals("618102331", p.refNo)
        assertEquals("6612", p.accountTail)
    }

    @Test fun kotakCardSpendIgnoresLimitAmount() {
        val p = parsed(sms("VK-KOTAKB", "Spent Rs.842.00 on card XX1234 at AMAZON PAY on 22-Nov-26. Avl Lmt Rs.50000"))
        assertEquals(84_200L, p.amountPaise)
        assertEquals("AMAZON PAY", p.merchantRaw)
        assertEquals(PayMode.CARD, p.payMode)
        assertEquals("1234", p.accountTail)
    }

    @Test fun creditFromPerson() {
        val p = parsed(sms("AX-HDFCBK", "Rs.5000.00 credited to a/c XX4821 on 23-Nov-26 by UPI from RAHUL SHARMA (VPA rahul@okaxis). UPI Ref 619500001."))
        assertEquals(Direction.CREDIT, p.direction)
        assertEquals(500_000L, p.amountPaise)
        assertEquals("RAHUL SHARMA", p.merchantRaw)
        assertEquals("619500001", p.refNo)
    }

    @Test fun refundIsACredit() {
        val p = parsed(sms("AX-HDFCBK", "Refund of Rs.350.00 for your order credited to your a/c XX4821 on 23-Nov. Ref 6194"))
        assertEquals(Direction.CREDIT, p.direction)
        assertEquals(35_000L, p.amountPaise)
        assertNull(p.refNo)
    }

    @Test fun otpMessageIsIgnored() {
        assertIgnored(sms("AX-HDFCBK", "123456 is your OTP for transaction of Rs.500.00 at AMAZON. Do not share it with anyone."), "otp")
    }

    @Test fun debitAlertWithOtpWarningStillParses() {
        val p = parsed(sms("AX-HDFCBK", "Rs.100 debited from a/c XX4821 to SOMESHOP. Never share OTP with anyone."))
        assertEquals(10_000L, p.amountPaise)
        assertEquals("SOMESHOP", p.merchantRaw)
    }

    @Test fun promoIsIgnored() {
        assertIgnored(sms("VM-HDFCBK", "Get pre-approved personal loan up to Rs.5,00,000. Apply now http://x.co/abc"), "promo")
    }

    @Test fun balanceOnlyIsIgnored() {
        assertIgnored(sms("AX-HDFCBK", "Avl Bal in a/c XX4821 is Rs.12,345.67 as on 23-Nov."), "balance")
    }

    @Test fun personalNumberIsNeverRead() {
        assertIgnored(sms("+919812345678", "Hey I sent you Rs.500 for lunch"), "personal sender")
    }

    @Test fun failedTransactionIsIgnored() {
        assertIgnored(sms("AX-HDFCBK", "Your UPI transaction of Rs.500 to X has failed. Amount debited if any will be refunded"), "failed")
    }

    @Test fun futureMandateIsIgnored() {
        assertIgnored(sms("AX-HDFCBK", "Rs.649 will be debited on 18-Nov for NETFLIX mandate"), "not completed")
    }

    @Test fun collectRequestIsIgnored() {
        assertIgnored(sms("AX-HDFCBK", "RAHUL has requested money Rs.500 on UPI. Approve in your app"))
    }

    @Test fun debitWithoutAmountIsUnreadable() {
        val r = sms("AX-HDFCBK", "HDFC Bank: Your a/c XX4821 was debited on 23-Nov. Check app for details.")
        assertTrue(r is ParseResult.Unreadable)
        r as ParseResult.Unreadable
        assertNull(r.amountPaise)
        assertEquals("AX-HDFCBK", r.sender)
        assertEquals(t0, r.receivedAt)
    }

    @Test fun amountButNoDirectionIsUnreadable() {
        val r = sms("AX-HDFCBK", "Txn alert Rs.480 processed on your a/c XX4821")
        assertTrue(r is ParseResult.Unreadable)
        assertEquals(48_000L, (r as ParseResult.Unreadable).amountPaise)
    }

    @Test fun indianDigitGrouping() {
        val p = parsed(sms("AX-HDFCBK", "Rs.1,23,456.78 debited from a/c XX4821 to PROPERTY TAX."))
        assertEquals(12_345_678L, p.amountPaise)
    }

    @Test fun inrAndRupeeSignForms() {
        assertEquals(25_050L, parsed(sms("AX-HDFCBK", "INR 250.50 debited from a/c XX4821 to SHOP")).amountPaise)
        assertEquals(9_900L, parsed(sms("AX-HDFCBK", "₹99 debited from a/c XX4821 to SHOP")).amountPaise)
    }

    @Test fun mandateDebitFindsMerchantAfterFor() {
        val p = parsed(sms("AX-HDFCBK", "Rs.649.00 debited for NETFLIX.COM via e-mandate on 18-Nov. Ref 618990210"))
        assertEquals("NETFLIX.COM", p.merchantRaw)
        assertEquals("618990210", p.refNo)
    }

    @Test fun atmWithdrawalIsCash() {
        val p = parsed(sms("AX-HDFCBK", "Rs.2000.00 withdrawn from a/c XX4821 at ATM on 22-Nov. Avl Bal Rs.5000"))
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals(200_000L, p.amountPaise)
        assertEquals(PayMode.CASH, p.payMode)
        assertEquals("ATM", p.merchantRaw)
    }

    @Test fun vpaPayeeIsKept() {
        val p = parsed(sms("AX-HDFCBK", "Rs.90.00 debited from a/c XX4821 on 22-Nov-26 to VPA 98xxxxxx21@ybl (UPI Ref No 619077310)"))
        assertEquals("98xxxxxx21@ybl", p.merchantRaw)
        assertEquals("619077310", p.refNo)
    }

    @Test fun creditCardSpendIsDebitNotCredit() {
        val p = parsed(sms("AX-HDFCBK", "Spent Rs.842.00 on HDFC Credit Card XX1234 at AMAZON on 22-Nov-26."))
        assertEquals(Direction.DEBIT, p.direction)
    }

    @Test fun smsKeyIsStableAcrossLiveAndRescan() {
        val body = "Rs.200.00 debited from a/c XX4821 to METRO CARD via UPI. Ref 619482330"
        val live = parser.parseSms("AX-HDFCBK", body, t0, null)
        val rescan = parser.parseSms("AX-HDFCBK", body, t0 + 40_000, 777L)
        assertEquals(parsed(live).sourceKey, parsed(rescan).sourceKey)
    }

    @Test fun differentMessagesGetDifferentKeys() {
        val a = parsed(sms("AX-HDFCBK", "Rs.20.00 debited from a/c XX4821 to CHAI. Ref 100000001"))
        val b = parsed(sms("AX-HDFCBK", "Rs.20.00 debited from a/c XX4821 to CHAI. Ref 100000002"))
        assertNotEquals(a.sourceKey, b.sourceKey)
    }

    @Test fun originalTextIsOnlyCarriedInMemory() {
        val p = parsed(sms("AX-HDFCBK", "Rs.200.00 debited from a/c XX4821 to METRO CARD"))
        assertTrue(p.originalText!!.startsWith("Rs.200.00"))
    }

    @Test fun emptyBodyIsIgnored() {
        assertIgnored(sms("AX-HDFCBK", "   "), "empty")
    }

    // ---- UPI app notifications ---------------------------------------------------------------

    private fun notif(pkg: String, title: String?, text: String?) = parser.parseNotification(pkg, title, text, t0, "key")

    @Test fun gpayPaid() {
        val p = parsed(notif("com.google.android.apps.nbu.paisa.user", "Payment successful", "You paid ₹200 to Metro Card"))
        assertEquals(20_000L, p.amountPaise)
        assertEquals(Direction.DEBIT, p.direction)
        assertEquals("Metro Card", p.merchantRaw)
        assertEquals(Source.NOTIFICATION, p.source)
        assertEquals(PayMode.UPI, p.payMode)
        assertNull(p.refNo)
    }

    @Test fun phonepePaidTitleAndText() {
        val p = parsed(notif("com.phonepe.app", "Paid ₹310", "Paid to Zomato"))
        assertEquals(31_000L, p.amountPaise)
        assertEquals("Zomato", p.merchantRaw)
    }

    @Test fun paytmReceived() {
        val p = parsed(notif("net.one97.paytm", "Money received", "₹500 received from Rahul Sharma"))
        assertEquals(Direction.CREDIT, p.direction)
        assertEquals(50_000L, p.amountPaise)
        assertEquals("Rahul Sharma", p.merchantRaw)
    }

    @Test fun payerPaidYouWording() {
        val p = parsed(notif("com.google.android.apps.nbu.paisa.user", "Rahul Sharma paid you ₹250", null))
        assertEquals(Direction.CREDIT, p.direction)
        assertEquals(25_000L, p.amountPaise)
        assertEquals("Rahul Sharma", p.merchantRaw)
    }

    @Test fun failedNotificationIsIgnored() {
        assertIgnored(notif("com.phonepe.app", "Payment failed", "Payment of ₹200 to Metro Card failed"))
    }

    @Test fun cashbackNotificationIsIgnored() {
        assertIgnored(notif("com.google.android.apps.nbu.paisa.user", "You earned ₹5 cashback", "Scratch card"))
    }

    @Test fun unknownPackageIsIgnored() {
        assertIgnored(notif("com.example.chat", "Paid ₹200", "to a friend"), "not a payments app")
    }

    @Test fun notificationKeyIsStableForSameNotification() {
        val a = parsed(notif("com.phonepe.app", "Paid ₹310", "Paid to Zomato"))
        val b = parsed(notif("com.phonepe.app", "Paid ₹310", "Paid to Zomato"))
        assertEquals(a.sourceKey, b.sourceKey)
    }
}
