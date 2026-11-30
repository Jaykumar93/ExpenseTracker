package com.tide.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CaptureLabelsTest {

    @Test
    fun senderLabel_mapsKnownBanks() {
        assertEquals("HDFC", CaptureLabels.senderLabel("VM-HDFCBK"))
        assertEquals("SBI", CaptureLabels.senderLabel("AX-SBIUPI"))
        assertEquals("ICICI", CaptureLabels.senderLabel("JD-ICICIB"))
        assertEquals("Axis", CaptureLabels.senderLabel("VK-AXISBK"))
        assertEquals("Kotak", CaptureLabels.senderLabel("BZ-KOTAKB"))
    }

    @Test
    fun senderLabel_cleansUnknownSenders() {
        assertEquals("Fedbnk", CaptureLabels.senderLabel("AD-FEDBNK"))
        assertEquals("+919800000000", CaptureLabels.senderLabel("+919800000000"))
    }

    @Test
    fun packageLabel_onlyKnownUpiApps() {
        assertEquals("GPay", CaptureLabels.packageLabel("com.google.android.apps.nbu.paisa.user"))
        assertEquals("PhonePe", CaptureLabels.packageLabel("com.phonepe.app"))
        assertEquals("Paytm", CaptureLabels.packageLabel("net.one97.paytm"))
        assertEquals(null, CaptureLabels.packageLabel("com.whatsapp"))
        assertEquals(3, CaptureLabels.upiPackages.size)
    }

    @Test
    fun fingerprint_isStableAndSensitiveToContent() {
        val a = CaptureLabels.fingerprint("sms", "VM-HDFCBK", "Rs.200 debited Ref 1")
        val b = CaptureLabels.fingerprint("sms", "VM-HDFCBK", "Rs.200 debited Ref 1")
        val c = CaptureLabels.fingerprint("sms", "VM-HDFCBK", "Rs.200 debited Ref 2")
        val d = CaptureLabels.fingerprint("notif", "VM-HDFCBK", "Rs.200 debited Ref 1")
        assertEquals(a, b)
        assertNotEquals(a, c)
        assertNotEquals(a, d)
        assertEquals(32, a.length)
    }

    @Test
    fun monthBoundaries_coverTheWholeMonth() {
        val zone = ZoneId.of("Asia/Kolkata")
        val mid = LocalDate.of(2026, 11, 23).atTime(13, 14).atZone(zone).toInstant().toEpochMilli()
        val start = CaptureLabels.monthStart(mid, zone)
        val end = CaptureLabels.nextMonthStart(mid, zone)
        assertEquals(LocalDate.of(2026, 11, 1).atStartOfDay(zone).toInstant().toEpochMilli(), start)
        assertEquals(LocalDate.of(2026, 12, 1).atStartOfDay(zone).toInstant().toEpochMilli(), end)
        assertTrue(mid in start until end)
    }
}
