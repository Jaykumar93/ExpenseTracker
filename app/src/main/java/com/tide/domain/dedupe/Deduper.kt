package com.tide.domain.dedupe

import com.tide.domain.model.Source
import com.tide.domain.parse.ParsedTxn
import javax.inject.Inject
import kotlin.math.abs

/**
 * Pairs the two halves of one payment (a bank SMS and a UPI-app notification) and never collapses
 * two real payments.
 *
 * Rules, in order:
 * 1. Same reference number, direction and amount is the same transaction (even a repeated delivery
 *    from the same source).
 * 2. Otherwise pair when direction and exact amount match, the times are within 10 minutes, the
 *    existing transaction has no source of the candidate's kind yet, and the reference numbers do
 *    not conflict (one missing, or equal).
 * 3. A transaction holds at most one SMS and one notification, so a second SMS for the same
 *    amount with a different reference becomes a new transaction.
 * 4. Manual entries never pair.
 * When several rows qualify the closest in time wins.
 *
 * Known limit: with no reference and identical amounts, a notification for a second payment can be
 * paired with the first payment's SMS if that SMS has no notification yet. Paying the same amount
 * to two places within 10 minutes is the only case that can confuse it.
 */
class Deduper @Inject constructor() {

    fun match(candidate: ParsedTxn, existing: List<TxnKey>): MatchResult {
        val ref = candidate.refNo?.trim()?.takeIf { it.isNotEmpty() }

        if (ref != null) {
            val same = existing.firstOrNull { e ->
                val er = e.refNo
                er != null && er.equals(ref, ignoreCase = true) &&
                    e.direction == candidate.direction && e.amountPaise == candidate.amountPaise
            }
            if (same != null) return MatchResult.Pair(same.id)
        }

        if (candidate.source == Source.MANUAL) return MatchResult.New

        val best = existing
            .filter { e ->
                e.direction == candidate.direction &&
                    e.amountPaise == candidate.amountPaise &&
                    abs(e.occurredAt - candidate.occurredAt) <= WINDOW_MS &&
                    slotFree(e, candidate.source) &&
                    !refConflict(e.refNo, ref)
            }
            .minByOrNull { abs(it.occurredAt - candidate.occurredAt) }

        return if (best != null) MatchResult.Pair(best.id) else MatchResult.New
    }

    private fun slotFree(e: TxnKey, source: Source): Boolean = when (source) {
        Source.SMS -> !e.hasSms
        Source.NOTIFICATION -> !e.hasNotification
        Source.MANUAL -> false
    }

    private fun refConflict(existingRef: String?, candidateRef: String?): Boolean {
        if (existingRef == null || candidateRef == null) return false
        return !existingRef.equals(candidateRef, ignoreCase = true)
    }

    companion object {
        const val WINDOW_MS: Long = 10 * 60 * 1000L
    }
}
