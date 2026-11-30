package com.tide.domain.dedupe

import com.tide.domain.model.Direction
import com.tide.domain.parse.ParsedTxn

/** The few fields of a saved transaction that matching needs. */
data class TxnKey(
    val id: Long,
    val amountPaise: Long,
    val direction: Direction,
    val refNo: String?,
    val hasSms: Boolean,
    val hasNotification: Boolean,
    val occurredAt: Long,
)

sealed interface MatchResult {
    /** The candidate is the other half of an existing transaction. */
    data class Pair(val existingId: Long) : MatchResult
    /** A new transaction. */
    data object New : MatchResult
}
