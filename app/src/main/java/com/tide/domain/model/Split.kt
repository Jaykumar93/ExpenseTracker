package com.tide.domain.model

/** Splitting one payment between several people. Money is integer paise. */
object Split {
    const val MAX_PEOPLE = 20

    /**
     * Your equal share when [people] pay together, or null when nothing is split (one person).
     * Rounds down to the paisa, so the rest owed to you is never short.
     */
    fun equalShare(amountPaise: Long, people: Int): Long? {
        if (people <= 1 || amountPaise <= 0) return null
        return amountPaise / people.coerceAtMost(MAX_PEOPLE)
    }

    /** A share is only kept if it is more than nothing and less than the whole payment. */
    fun validShare(amountPaise: Long, sharePaise: Long?): Long? =
        sharePaise?.takeIf { it in 1 until amountPaise }
}
