package com.tide.domain.parse

import com.tide.domain.model.Direction

internal enum class Bank { HDFC, SBI, ICICI, AXIS, KOTAK, OTHER }

/**
 * Bank-specific hooks. Each bank gets a first try at the merchant using its own wording. If a hook
 * finds nothing, the generic extraction in [Extract] runs. Account, amount and reference
 * extraction is shared because the wording is very similar across banks.
 */
internal object BankParsers {
    fun detect(sender: String, body: String): Bank {
        val s = sender.uppercase()
        val b = body.uppercase()
        return when {
            s.contains("HDFC") -> Bank.HDFC
            s.contains("SBI") -> Bank.SBI
            s.contains("ICICI") -> Bank.ICICI
            s.contains("AXIS") -> Bank.AXIS
            s.contains("KOTAK") -> Bank.KOTAK
            b.contains("HDFC BANK") -> Bank.HDFC
            b.contains("ICICI BANK") -> Bank.ICICI
            b.contains("AXIS BANK") -> Bank.AXIS
            b.contains("KOTAK") -> Bank.KOTAK
            b.contains("SBI") || b.contains("STATE BANK") -> Bank.SBI
            else -> Bank.OTHER
        }
    }

    // ICICI: "debited for Rs 649.00 on 22-Nov-26; NETFLIX.COM credited. UPI:618990210"
    private val iciciCredited = Regex("""(?i);\s*([A-Za-z0-9 .&*'\-]{2,40}?)\s+credited\b""")
    // Axis: "(UPI/P2M/618102331/CULT FIT)"
    private val axisUpi = Regex("""(?i)\(UPI/[A-Z0-9]+/\d+/([^)/]+)\)""")
    // SBI: "trf to BIGBASKET*PAY Refno 619033912" and "by transfer from NAME"
    private val sbiTrf = Regex("""(?i)\b(?:trf|transfer(?:red)?)\s+to\s+([A-Za-z0-9@_*&'.\- ]{2,40}?)(?=\s+(?:ref|refno|on|via|upi)\b|[,;(]|\.(?:\s|$)|\s*$)""")
    private val sbiFrom = Regex("""(?i)\bby\s+transfer\s+from\s+([A-Za-z0-9@_*&'.\- ]{2,40}?)(?=\s+(?:ref|refno|on|via|upi)\b|[,;(]|\.(?:\s|$)|\s*$)""")
    // HDFC: "To VPA name@bank (NAME)" style and "Info: NAME"
    private val hdfcInfo = Regex("""(?i)\bInfo:\s*([A-Za-z0-9 .&*'\-]{2,40}?)(?=[.,;]|\s*$)""")

    fun merchant(bank: Bank, body: String, direction: Direction): String? {
        val raw = when (bank) {
            Bank.ICICI -> if (direction == Direction.DEBIT) iciciCredited.find(body)?.groupValues?.get(1) else null
            Bank.AXIS -> axisUpi.find(body)?.groupValues?.get(1)
            Bank.SBI -> (if (direction == Direction.DEBIT) sbiTrf else sbiFrom).find(body)?.groupValues?.get(1)
            Bank.HDFC -> hdfcInfo.find(body)?.groupValues?.get(1)
            Bank.KOTAK, Bank.OTHER -> null
        }
        return Extract.cleanName(raw)
    }
}
