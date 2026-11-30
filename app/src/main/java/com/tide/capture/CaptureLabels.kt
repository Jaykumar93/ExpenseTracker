package com.tide.capture

import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId

/** Pure helpers for labels and fingerprints. No Android imports so they can be unit-tested. */
object CaptureLabels {

    private val knownBanks = listOf(
        "HDFC" to "HDFC", "SBI" to "SBI", "ICICI" to "ICICI", "AXIS" to "Axis", "KOTAK" to "Kotak",
        "PNB" to "PNB", "BOB" to "Bank of Baroda", "IDFC" to "IDFC First", "YESB" to "Yes Bank",
        "CANBNK" to "Canara", "UNION" to "Union Bank", "INDUS" to "IndusInd",
    )

    /** "VM-HDFCBK" becomes "HDFC". Unknown senders are cleaned and title-cased. */
    fun senderLabel(sender: String): String {
        val cleaned = sender.trim().replace(Regex("^[A-Za-z0-9]{2}-"), "").uppercase()
        knownBanks.firstOrNull { cleaned.contains(it.first) }?.let { return it.second }
        if (cleaned.isEmpty()) return sender.trim()
        return cleaned.lowercase().replaceFirstChar { it.uppercase() }
    }

    fun packageLabel(pkg: String): String? = when (pkg) {
        "com.google.android.apps.nbu.paisa.user" -> "GPay"
        "com.phonepe.app" -> "PhonePe"
        "net.one97.paytm" -> "Paytm"
        else -> null
    }

    /** The packages whose notifications are forwarded to the parser. */
    val upiPackages: Set<String> = setOf(
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
    )

    /**
     * Stable fingerprint of a message, independent of the SMS database id, so a live receive and a later
     * inbox rescan of the same message produce the same key.
     */
    fun fingerprint(kind: String, a: String, b: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$kind|$a|$b".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    /** Start of the month containing [nowMillis], in [zone]. */
    fun monthStart(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().withDayOfMonth(1)
        return date.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    /** Start of the next month. */
    fun nextMonthStart(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().withDayOfMonth(1).plusMonths(1)
        return date.atStartOfDay(zone).toInstant().toEpochMilli()
    }
}
