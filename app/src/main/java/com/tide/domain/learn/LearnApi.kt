package com.tide.domain.learn

/** One tagged payment from history, used for learning. */
data class Sample(
    val merchant: String,
    val category: String,
    val occurredAt: Long,
    val amountPaise: Long,
)

data class Suggestion(
    val category: String,
    /** 0 to 100. */
    val confidence: Int,
    /** Short plain-language reason, for example "You usually pay for lunch around now." */
    val reason: String,
    val habitName: String? = null,
)
