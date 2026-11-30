package com.tide.domain.parse

/** Tells bank and app senders (alphanumeric headers such as AX-HDFCBK) from personal numbers. */
object SenderFilter {
    /** A personal contact: starts with a plus or is mostly digits. Personal chats are never read. */
    fun isPersonal(sender: String): Boolean {
        val s = sender.trim()
        if (s.isEmpty()) return true
        if (s.startsWith("+")) return true
        val digits = s.count { it.isDigit() }
        return digits >= 7 && digits >= s.length - 1
    }

    fun isBankLike(sender: String): Boolean = !isPersonal(sender)
}
