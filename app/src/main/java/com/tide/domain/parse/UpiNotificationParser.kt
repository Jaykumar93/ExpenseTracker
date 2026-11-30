package com.tide.domain.parse

import com.tide.domain.model.Direction
import com.tide.domain.model.PayMode
import com.tide.domain.model.Source

/** Reads payment notifications from UPI apps (GPay, PhonePe, Paytm, BHIM). */
internal object UpiNotificationParser {
    val packages = setOf(
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
    )

    private val notDone = Regex("""(?i)\b(?:failed|declined|unsuccessful|pending|processing|could not|requests?|requested|reminder|due)\b""")
    private val reward = Regex("""(?i)\b(?:cashback|reward|scratch|offer|earned|coupon)\b""")
    private val creditWords = Regex("""(?i)\b(?:received|credited|paid you|sent you|added to)\b""")
    private val debitWords = Regex("""(?i)\b(?:paid|sent|payment of|debited|transferred)\b""")

    private const val END =
        """(?=\s+(?:on|via|ref|using|from|upi|at)\b|[,;(]|\.(?:\s|$)|\s*$)"""
    private val toName = Regex("""(?i)\bto\s+([A-Za-z0-9@_*&'.\- ]{2,40}?)$END""")
    private val fromName = Regex("""(?i)\bfrom\s+([A-Za-z0-9@_*&'.\- ]{2,40}?)$END""")
    private val payerPaidYou = Regex("""(?i)(?:^|\s)([A-Za-z][A-Za-z .'\-]{1,40}?)\s+(?:paid|sent)\s+you\b""")

    fun parse(packageName: String, title: String?, text: String?, postedAt: Long): ParseResult {
        if (packageName !in packages) return ParseResult.Ignored("not a payments app")
        val full = listOfNotNull(title, text).joinToString(" ").trim()
        if (full.isEmpty()) return ParseResult.Ignored("empty")
        if (notDone.containsMatchIn(full)) return ParseResult.Ignored("not completed")
        if (reward.containsMatchIn(full)) return ParseResult.Ignored("reward")
        val direction = when {
            creditWords.containsMatchIn(full) -> Direction.CREDIT
            debitWords.containsMatchIn(full) -> Direction.DEBIT
            else -> return ParseResult.Ignored("not a payment")
        }
        val amount = Extract.amount(full) ?: return ParseResult.Ignored("no amount")
        val raw = if (direction == Direction.DEBIT) {
            toName.find(full)?.groupValues?.get(1)
        } else {
            fromName.find(full)?.groupValues?.get(1) ?: payerPaidYou.find(full)?.groupValues?.get(1)
        }
        val merchant = Extract.cleanName(raw)
        return ParseResult.Parsed(
            ParsedTxn(
                amountPaise = amount,
                direction = direction,
                merchantRaw = merchant,
                accountTail = null,
                refNo = null,
                occurredAt = postedAt,
                payMode = PayMode.UPI,
                source = Source.NOTIFICATION,
                sourceKey = "notif:" + Extract.sha("$packageName|$title|$text|$postedAt"),
                sender = packageName,
                originalText = full,
            ),
        )
    }
}
