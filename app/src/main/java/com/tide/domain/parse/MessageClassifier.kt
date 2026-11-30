package com.tide.domain.parse

import com.tide.domain.model.Direction

internal sealed interface Classification {
    /** A completed payment in the given direction. */
    data class Payment(val direction: Direction) : Classification
    /** Not a payment: OTP, promo, balance, failed, future, or personal. Never stored. */
    data class Skip(val reason: String) : Classification
    /** Looks like a transaction alert but the direction could not be told. */
    data object Doubtful : Classification
}

/** Decides what kind of message this is before any field is extracted. */
internal object MessageClassifier {
    private val failed = Regex("""(?i)\b(?:failed|declined|unsuccessful|not successful|could not be processed|was rejected)\b""")
    private val future = Regex("""(?i)\b(?:will be (?:debited|credited|deducted|charged)|is due|are due|payment due|bill due|due on|has requested|requested money|collect request|request for|upcoming|scheduled)\b""")
    private val otp = Regex("""(?i)\b(?:otp|one[- ]time password|verification code|passcode)\b""")
    private val promo = Regex("""(?i)(?:\boffers?\b|apply now|pre-?approved|\bloan\b|click |https?://|www\.|bit\.ly|download|t&c|limited time|congratulations|\bwin\b|\blucky\b|cashback offer|reward points)""")
    private val balance = Regex("""(?i)(?:avl\.?\s*bal|available\s+bal|a/c\s*bal|balance\s+(?:is|as)|\bbal\s*:|mini statement)""")
    private val debitVerb = Regex("""(?i)\b(?:debited|debit|spent|paid|sent|withdrawn|purchase|purchased|transferred|trf|deducted|charged)\b""")
    private val creditVerb = Regex("""(?i)\b(?:credited|credit|received|deposited|refund|refunded|reversed|reversal)\b""")
    private val accountMarker = Regex("""(?i)(?:a/c|account|acct|\bcard\b|\bupi\b|\bvpa\b|\bref\b|\bxx\d|\*{2,}\d)""")
    private val txnWords = Regex("""(?i)\b(?:txn|transaction|a/c|account|card)\b""")
    private val cardPhrase = Regex("""(?i)(?:debit|credit)\s+card""")

    fun classify(body: String, bankLike: Boolean, hasAmount: Boolean): Classification {
        if (failed.containsMatchIn(body)) return Classification.Skip("failed")
        if (future.containsMatchIn(body)) return Classification.Skip("not completed")
        val scan = cardPhrase.replace(body, "card")
        val d = debitVerb.find(scan)?.range?.first ?: -1
        val c = creditVerb.find(scan)?.range?.first ?: -1
        if (d < 0 && c < 0) {
            if (otp.containsMatchIn(body)) return Classification.Skip("otp")
            if (balance.containsMatchIn(body)) return Classification.Skip("balance")
            if (promo.containsMatchIn(body)) return Classification.Skip("promo")
            if (bankLike && hasAmount && txnWords.containsMatchIn(body)) return Classification.Doubtful
            return Classification.Skip("no payment words")
        }
        if (promo.containsMatchIn(body) && !accountMarker.containsMatchIn(body)) return Classification.Skip("promo")
        val direction = if (d >= 0 && (c < 0 || d < c)) Direction.DEBIT else Direction.CREDIT
        return Classification.Payment(direction)
    }
}
