package com.tide.domain.learn

import com.tide.domain.model.Habit
import com.tide.domain.model.RecurringCandidate
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Finds repeating routines (weekday lunch) and recurring bills (Netflix on the 18th). */
class HabitMiner @Inject constructor(private val normalizer: MerchantNormalizer) {

    fun mineHabits(history: List<Sample>, zone: ZoneId = ZoneId.systemDefault()): List<Habit> {
        data class Pt(val s: Sample, val hour: Double, val group: Int)

        val points = history.map {
            val t = Instant.ofEpochMilli(it.occurredAt).atZone(zone)
            Pt(it, t.hour + t.minute / 60.0, if (t.dayOfWeek.value >= 6) 1 else 0)
        }
        val habits = mutableListOf<Habit>()
        for (group in listOf(0, 1)) {
            val sorted = points.filter { it.group == group }.sortedBy { it.hour }
            // Split into clusters wherever there is a gap of more than 1.5 hours.
            val clusters = mutableListOf<MutableList<Pt>>()
            for (p in sorted) {
                if (clusters.isEmpty() || p.hour - clusters.last().last().hour > 1.5) clusters.add(mutableListOf(p))
                else clusters.last().add(p)
            }
            for (cluster in clusters) {
                if (cluster.size < MIN_SUPPORT) continue
                val byCat = cluster.groupBy { it.s.category }
                val (cat, members) = byCat.maxByOrNull { it.value.size } ?: continue
                val share = members.size.toDouble() / cluster.size
                if (members.size < MIN_SUPPORT || share < 0.6) continue

                val amounts = members.map { it.s.amountPaise }.sorted()
                val lo = amounts[(amounts.size * 0.1).toInt().coerceIn(0, amounts.size - 1)]
                val hi = amounts[(amounts.size * 0.9).toInt().coerceIn(0, amounts.size - 1)]
                val hours = members.map { it.hour }
                val rep = hours.average()
                habits += Habit(
                    id = 0,
                    name = CategorySuggester.habitName(cat, rep, group),
                    weekdays = if (group == 0) setOf(1, 2, 3, 4, 5) else setOf(6, 7),
                    startHour = floor(hours.min()).toInt().coerceIn(0, 23),
                    endHour = ceil(hours.max()).toInt().coerceIn(1, 24),
                    minPaise = lo,
                    maxPaise = hi,
                    category = cat,
                    support = members.size,
                    confidence = (share * 100).roundToInt().coerceAtMost(98),
                    active = true,
                    sampleHours = hours.map { it.toFloat() },
                )
            }
        }
        return habits.sortedByDescending { it.support }
    }

    fun findRecurring(history: List<Sample>, zone: ZoneId = ZoneId.systemDefault()): List<RecurringCandidate> {
        val out = mutableListOf<RecurringCandidate>()
        history.groupBy { normalizer.normalize(it.merchant) }.forEach { (key, group) ->
            if (key.isEmpty() || group.size < 3) return@forEach
            val sorted = group.sortedBy { it.occurredAt }
            val gaps = sorted.zipWithNext { a, b -> (b.occurredAt - a.occurredAt) / DAY_MS.toDouble() }
            if (gaps.any { it < 24.0 || it > 37.0 }) return@forEach
            val amounts = sorted.map { it.amountPaise }.sorted()
            val median = amounts[amounts.size / 2]
            if (median <= 0 || amounts.any { abs(it - median) > 0.05 * median }) return@forEach
            val day = Instant.ofEpochMilli(sorted.last().occurredAt).atZone(zone).dayOfMonth
            val cat = sorted.groupBy { it.category }.maxByOrNull { it.value.size }!!.key
            out += RecurringCandidate(
                merchant = normalizer.display(sorted.last().merchant),
                amountPaise = median,
                dayOfMonth = day,
                category = cat,
                occurrences = sorted.size,
            )
        }
        return out.sortedByDescending { it.occurrences }
    }

    private companion object {
        const val MIN_SUPPORT = 6
        const val DAY_MS = 86_400_000L
    }
}
