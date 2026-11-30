package com.tide.domain.parse

import com.tide.domain.model.Direction
import com.tide.domain.model.PayMode
import com.tide.domain.model.Source

/** A payment found in an SMS or a notification, before it is saved. */
data class ParsedTxn(
    val amountPaise: Long,
    val direction: Direction,
    /** Merchant or VPA text as written in the message, may be null. */
    val merchantRaw: String?,
    val accountTail: String?,
    /** UPI reference or RRN, when the message has one. */
    val refNo: String?,
    val occurredAt: Long,
    val payMode: PayMode,
    val source: Source,
    /** Stable key so a rescan never adds the same message twice. */
    val sourceKey: String,
    val sender: String,
    /** Original message text, only kept in memory. The caller decides whether to store it. */
    val originalText: String?,
)

sealed interface ParseResult {
    data class Parsed(val txn: ParsedTxn) : ParseResult
    /** Not a payment (OTP, promo, balance, personal chat). Never stored. */
    data class Ignored(val reason: String) : ParseResult
    /** Looks like a money message but could not be understood. Goes to the "Couldn't read" queue. */
    data class Unreadable(val sender: String, val receivedAt: Long, val amountPaise: Long?) : ParseResult
}

interface MessageParser {
    fun parseSms(sender: String, body: String, receivedAt: Long, smsId: Long?): ParseResult
    fun parseNotification(packageName: String, title: String?, text: String?, postedAt: Long, key: String): ParseResult
}
