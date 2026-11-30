package com.tide.domain.learn

import com.tide.domain.model.MerchantRule
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Guesses a category for a new payment. Four sources, strongest first:
 * 1. A merchant rule the user set ("Always tag Swiggy as Food"), 98.
 * 2. This merchant's own history, Laplace-smoothed with recency decay.
 * 3. The seed dictionary of well-known merchants, 80.
 * 4. A habit match (same weekday group, hour window and amount band), then naive Bayes.
 * The highest confidence wins; ties go to the earlier source in the list above.
 */
class CategorySuggester @Inject constructor(private val normalizer: MerchantNormalizer) {

    fun suggest(
        merchantRaw: String?,
        amountPaise: Long,
        atMillis: Long,
        rules: List<MerchantRule>,
        history: List<Sample>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Suggestion? {
        val key = normalizer.normalize(merchantRaw)
        val display = normalizer.display(merchantRaw)

        if (key.isNotEmpty()) {
            rules.firstOrNull { r ->
                normalizer.normalize(r.name) == key || r.aliases.any { normalizer.normalize(it) == key }
            }?.let {
                return Suggestion(it.category, 98, "You always tag $display as ${it.category}.")
            }
        }

        val candidates = mutableListOf<Suggestion>()
        merchantHistory(key, display, atMillis, history)?.let { candidates += it }
        if (key.isNotEmpty()) {
            SeedMerchants.lookup(key)?.let { candidates += Suggestion(it, 80, "$display is usually $it.") }
        }
        habitMatch(amountPaise, atMillis, history, zone)?.let { candidates += it }
        naiveBayes(key, amountPaise, atMillis, history, zone)?.let { candidates += it }

        return candidates.maxWithOrNull(compareBy<Suggestion> { it.confidence }.thenBy { -candidates.indexOf(it) })
    }

    // 2. merchant history -------------------------------------------------------------------
    private fun merchantHistory(key: String, display: String, now: Long, history: List<Sample>): Suggestion? {
        if (key.isEmpty()) return null
        val same = history.filter { normalizer.normalize(it.merchant) == key }
        if (same.isEmpty()) return null
        val byCat = weightedByCategory(same, now)
        val total = byCat.values.sum()
        val (cat, top) = byCat.maxByOrNull { it.value } ?: return null
        val conf = ((top + 0.5) / (total + 1.0) * 100).roundToInt().coerceAtMost(97)
        return Suggestion(cat, conf, "You tagged $display as $cat before.")
    }

    // 4a. habit match -----------------------------------------------------------------------
    private fun habitMatch(amount: Long, now: Long, history: List<Sample>, zone: ZoneId): Suggestion? {
        val q = features(now, zone)
        val matches = history.filter { s ->
            val f = features(s.occurredAt, zone)
            f.dayGroup == q.dayGroup && hourDistance(f.hour, q.hour) <= 1.5 && amountClose(s.amountPaise, amount)
        }
        if (matches.size < 3) return null
        val byCat = weightedByCategory(matches, now)
        val total = byCat.values.sum()
        val (cat, top) = byCat.maxByOrNull { it.value } ?: return null
        val conf = ((top + 0.5) / (total + 1.0) * 100).roundToInt().coerceAtMost(92)
        return Suggestion(cat, conf, habitReason(cat, q.hour, q.dayGroup), habitName(cat, q.hour, q.dayGroup))
    }

    // 4b. naive Bayes -----------------------------------------------------------------------
    private fun naiveBayes(key: String, amount: Long, now: Long, history: List<Sample>, zone: ZoneId): Suggestion? {
        if (history.size < 10) return null
        val cats = history.map { it.category }.distinct()
        if (cats.size < 2) return null
        val q = features(now, zone)
        val qTokens = tokens(key)
        val qBand = amountBand(amount)
        val qHourBucket = (q.hour / 3).toInt()

        val logScores = cats.associateWith { cat ->
            val ofCat = history.filter { it.category == cat }
            var s = ln((ofCat.size + 1.0) / (history.size + cats.size))
            val tokenCounts = ofCat.flatMap { tokens(normalizer.normalize(it.merchant)) }
            val vocab = history.flatMap { tokens(normalizer.normalize(it.merchant)) }.toSet().size + 1
            for (t in qTokens) s += ln((tokenCounts.count { it == t } + 1.0) / (tokenCounts.size + vocab))
            val feats = ofCat.map { features(it.occurredAt, zone) }
            s += ln((feats.count { it.dayGroup == q.dayGroup } + 1.0) / (ofCat.size + 2.0))
            s += ln((feats.count { (it.hour / 3).toInt() == qHourBucket } + 1.0) / (ofCat.size + 8.0))
            s += ln((ofCat.count { amountBand(it.amountPaise) == qBand } + 1.0) / (ofCat.size + 10.0))
            s
        }
        val maxLog = logScores.values.max()
        val exps = logScores.mapValues { exp(it.value - maxLog) }
        val sum = exps.values.sum()
        val (best, v) = exps.maxByOrNull { it.value } ?: return null
        val posterior = v / sum
        if (posterior < 0.45) return null
        val conf = min(80, (posterior * 100).roundToInt())
        return Suggestion(best, conf, "Payments like this have usually been $best.")
    }

    // helpers -------------------------------------------------------------------------------
    private data class Feat(val dayGroup: Int, val hour: Double)

    private fun features(millis: Long, zone: ZoneId): Feat {
        val t = Instant.ofEpochMilli(millis).atZone(zone)
        return Feat(if (t.dayOfWeek.value >= 6) 1 else 0, t.hour + t.minute / 60.0)
    }

    private fun hourDistance(a: Double, b: Double): Double {
        val d = abs(a - b)
        return min(d, 24 - d)
    }

    private fun amountClose(a: Long, b: Long): Boolean {
        if (a <= 0 || b <= 0) return false
        val r = a.toDouble() / b
        return r in 0.5..2.0
    }

    private fun amountBand(paise: Long): Int {
        val rupees = (paise / 100.0).coerceAtLeast(1.0)
        return (ln(rupees) / ln(2.0)).toInt().coerceIn(0, 9)
    }

    private fun tokens(key: String): List<String> = key.split(" ").filter { it.isNotEmpty() }

    private fun weightedByCategory(samples: List<Sample>, now: Long): Map<String, Double> {
        val out = mutableMapOf<String, Double>()
        for (s in samples) {
            val ageDays = ((now - s.occurredAt).coerceAtLeast(0L)) / DAY_MS.toDouble()
            val w = 0.5.pow(ageDays / HALF_LIFE_DAYS)
            out[s.category] = (out[s.category] ?: 0.0) + w
        }
        return out
    }

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val HALF_LIFE_DAYS = 90.0

        internal fun habitReason(cat: String, hour: Double, dayGroup: Int): String = when {
            cat == "Food" && hour in 11.0..15.5 -> "You usually pay for lunch around now."
            cat == "Food" && hour in 6.0..10.99 -> "You usually pay for breakfast around now."
            cat == "Food" && hour in 17.0..22.5 -> "You usually pay for dinner around now."
            cat == "Transport" && dayGroup == 0 && hour in 6.0..10.99 -> "You usually pay for your commute around now."
            else -> "You usually tag payments like this as $cat."
        }

        internal fun habitName(cat: String, hour: Double, dayGroup: Int): String {
            val day = if (dayGroup == 0) "Weekday" else "Weekend"
            return when {
                cat == "Food" && hour in 11.0..15.5 -> "$day lunch"
                cat == "Food" && hour in 6.0..10.99 -> "$day breakfast"
                cat == "Food" && hour in 17.0..22.5 -> "$day dinner"
                cat == "Transport" && dayGroup == 0 && hour in 6.0..10.99 -> "Morning commute"
                else -> "$day ${cat.lowercase()}"
            }
        }
    }
}
