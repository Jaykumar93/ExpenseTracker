package com.tide.domain.parse

import com.tide.domain.model.Direction
import com.tide.domain.model.PayMode
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest

/** Field extraction shared by the SMS and notification parsers. */
internal object Extract {
    private val currencyAmount =
        Regex("""(?i)(?:\b(?:rs\.?|inr)|₹)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""")
    private val bareAmount =
        Regex("""(?i)\b(?:debited|credited|spent|paid|sent|withdrawn|received)\s+(?:by|with|for|of)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)\b""")
    private val skipContext = listOf("avl", "bal", "balance", "limit", "lmt", "available", "outstanding", "min due", "minimum")

    private val account =
        Regex("""(?i)(?:a/c|a\.c\.?|acct|account|card)(?:\s+(?:no\.?|number|ending(?:\s+with)?))?\s*[:\-]?\s*(?:[x*]+\s*)?(\d{3,6})\b""")

    private val refPatterns = listOf(
        Regex("""(?i)\bupi/(?:[a-z0-9]+/)?(\d{9,})/"""),
        Regex(
            """(?i)\b(?:upi\s*ref(?:erence)?(?:\s*(?:no|number|id))?|ref(?:erence)?(?:\s*(?:no|number|id))?|rrn|utr|txn\s*id|transaction\s*(?:id|ref(?:erence)?))\.?\s*[:\-#]?\s*((?=[A-Za-z0-9]*\d)[A-Za-z0-9]{6,20})""",
        ),
        Regex("""(?i)\bupi\s*[:\-]\s*(\d{9,})"""),
    )

    private const val NAME = """([A-Za-z0-9@_*&'.\- ]{2,40}?)"""
    private const val END =
        """(?=\s+(?:on|via|ref|refno|upi|using|from|avl|bal|call|if|not|txn|utr|rrn|dated|date)\b|[,;(]|\.(?:\s|$)|\s*$)"""

    private val upiSlashMerchant = Regex("""(?i)\bupi/(?:[a-z0-9]+/)?\d{9,}/([^/)\n]{2,40})""")
    private val debitTo = Regex("""(?i)\bto\s+(?:vpa\s+)?$NAME$END""")
    private val debitAt = Regex("""(?i)\bat\s+$NAME$END""")
    private val debitFor = Regex("""(?i)\bfor\s+$NAME$END""")
    private val creditFrom = Regex("""(?i)\bfrom\s+(?:vpa\s+)?$NAME$END""")

    private val blocked = setOf("your a/c", "a/c", "account", "your account", "bank", "upi", "you", "me", "your bank")

    fun toPaise(s: String): Long? = try {
        BigDecimal(s.replace(",", "")).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
    } catch (e: NumberFormatException) {
        null
    }

    /** First money amount that is not a balance, limit or similar. */
    fun amount(text: String): Long? {
        for (m in currencyAmount.findAll(text)) {
            val start = m.range.first
            val ctx = text.substring(maxOf(0, start - 24), start).lowercase()
            if (skipContext.any { ctx.contains(it) }) continue
            val v = toPaise(m.groupValues[1]) ?: continue
            if (v > 0) return v
        }
        return null
    }

    /** Fallback for wording like "debited by 880.0" with no currency sign. */
    fun bareAmount(text: String): Long? {
        val m = bareAmount.find(text) ?: return null
        return toPaise(m.groupValues[1])?.takeIf { it > 0 }
    }

    fun accountTail(text: String): String? =
        account.find(text)?.groupValues?.get(1)?.takeLast(4)

    fun ref(text: String): String? {
        for (p in refPatterns) {
            val m = p.find(text) ?: continue
            return m.groupValues[1]
        }
        return null
    }

    private fun clean(name: String?): String? {
        if (name == null) return null
        val n = name.trim().trimEnd('.', ',', ';', ' ').trim()
        if (n.length < 2) return null
        val lower = n.lowercase()
        if (lower in blocked) return null
        if (lower.startsWith("a/c") || lower.startsWith("your ") || lower.contains("a/c")) return null
        if (Regex("""(?i)^(?:rs|inr)\b""").containsMatchIn(n) || n.startsWith("₹")) return null
        if (n.all { it.isDigit() || it in " .-/" }) return null
        return n
    }

    fun merchant(text: String, direction: Direction): String? {
        val m = upiSlashMerchant.find(text)?.groupValues?.get(1)
        clean(m)?.let { return it }
        if (direction == Direction.DEBIT) {
            clean(debitTo.find(text)?.groupValues?.get(1))?.let { return it }
            clean(debitAt.find(text)?.groupValues?.get(1))?.let { return it }
            clean(debitFor.find(text)?.groupValues?.get(1))?.let { return it }
        } else {
            clean(creditFrom.find(text)?.groupValues?.get(1))?.let { return it }
        }
        return null
    }

    /** Clean a candidate produced by a bank-specific hook. */
    fun cleanName(name: String?): String? = clean(name)

    fun payMode(text: String): PayMode {
        val l = text.lowercase()
        return when {
            l.contains("upi") || l.contains("vpa") -> PayMode.UPI
            Regex("""\bcard\b""").containsMatchIn(l) -> PayMode.CARD
            l.contains("atm") || l.contains("cash") -> PayMode.CASH
            else -> PayMode.OTHER
        }
    }

    fun sha(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.take(8).joinToString("") { "%02x".format(it) }
    }
}
