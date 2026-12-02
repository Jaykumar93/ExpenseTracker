package com.tide.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.Direction
import com.tide.domain.model.Money
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import com.tide.domain.repo.HabitRepository
import com.tide.domain.repo.TransactionRepository
import com.tide.ui.home.Periods
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

enum class InsightPeriod { MONTH, WEEK }

data class Slice(val category: String?, val label: String, val paise: Long, val percent: Int)
data class Place(val merchant: String, val category: String?, val count: Int, val paise: Long)

data class InsightsUiState(
    val loading: Boolean = true,
    val period: InsightPeriod = InsightPeriod.MONTH,
    val totalPaise: Long = 0,
    val slices: List<Slice> = emptyList(),
    /** heat[part][weekday]: part 0 morning, 1 midday, 2 evening; weekday 0 Monday to 6 Sunday. Levels 0..3. */
    val heat: List<List<Int>> = List(3) { List(7) { 0 } },
    /** The amount (paise) behind each heatmap cell, same layout as [heat]. */
    val heatPaise: List<List<Long>> = List(3) { List(7) { 0L } },
    val takeaway: String = "",
    val deltaPaise: Long = 0,
    val hasPrevious: Boolean = false,
    val previousLabel: String = "last month",
    val foodChangePercent: Int? = null,
    val places: List<Place> = emptyList(),
    val periodLabel: String = "",
    val habitCount: Int = 0,
    val billCount: Int = 0,
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    transactions: TransactionRepository,
    habits: HabitRepository,
) : ViewModel() {

    private val period = MutableStateFlow(InsightPeriod.MONTH)

    val state: StateFlow<InsightsUiState> = combine(
        transactions.observeAll(),
        habits.observeAll(),
        habits.observeCandidates(),
        period,
    ) { txns, hs, cands, p -> build(txns, p, hs.size, cands.size) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun setPeriod(p: InsightPeriod) {
        period.value = p
    }

    private fun build(txns: List<Txn>, p: InsightPeriod, habitCount: Int, billCount: Int): InsightsUiState {
        val now = System.currentTimeMillis()
        val today = Periods.toDate(now)
        val start: LocalDate
        val prevStart: LocalDate
        val prevEnd: LocalDate // exclusive
        when (p) {
            InsightPeriod.MONTH -> {
                start = today.withDayOfMonth(1)
                prevStart = start.minusMonths(1)
                val elapsed = today.toEpochDay() - start.toEpochDay() + 1
                val sameSpan = prevStart.plusDays(elapsed)
                prevEnd = if (sameSpan.isAfter(start)) start else sameSpan
            }
            InsightPeriod.WEEK -> {
                start = today.minusDays(6)
                prevStart = start.minusDays(7)
                prevEnd = start
            }
        }
        val from = Periods.startOf(start)
        val prevFrom = Periods.startOf(prevStart)
        val prevTo = Periods.startOf(prevEnd)

        val debits = txns.filter { it.direction == Direction.DEBIT }
        val cur = debits.filter { it.occurredAt >= from }
        val prev = debits.filter { it.occurredAt in prevFrom until prevTo }
        val total = cur.sumOf { it.myPaise }

        // Category slices: tagged payments by category, untagged together.
        val tagged = cur.filter { it.status == TxnStatus.OK && it.category != null }
            .groupBy { it.category!! }.mapValues { e -> e.value.sumOf { it.myPaise } }
        val untagged = cur.filter { it.status != TxnStatus.OK }.sumOf { it.myPaise }
        val raw = tagged.entries.sortedByDescending { it.value }.map { it.key to it.value } +
            (if (untagged > 0) listOf<Pair<String?, Long>>(null to untagged) else emptyList())
        val sliceTotal = raw.sumOf { it.second }.coerceAtLeast(1)
        val slices = raw.map { (cat, paise) ->
            Slice(cat, cat ?: "Untagged", paise, Math.round(paise * 100f / sliceTotal))
        }

        val (heat, takeaway, heatPaise) = heatmap(cur, start, today)

        val prevTotal = prev.sumOf { it.myPaise }
        val foodNow = cur.filter { it.status == TxnStatus.OK && it.category == "Food" }.sumOf { it.myPaise }
        val foodPrev = prev.filter { it.status == TxnStatus.OK && it.category == "Food" }.sumOf { it.myPaise }
        val foodChange = if (foodPrev > 0) Math.round((foodNow - foodPrev) * 100f / foodPrev) else null

        val places = cur.groupBy { it.merchant }.map { (m, rows) ->
            val cat = rows.groupBy { it.category }.maxByOrNull { it.value.size }?.key
            Place(m, cat, rows.size, rows.sumOf { it.myPaise })
        }.sortedByDescending { it.paise }.take(3)

        return InsightsUiState(
            loading = false,
            period = p,
            totalPaise = total,
            slices = slices,
            heat = heat,
            heatPaise = heatPaise,
            takeaway = takeaway,
            deltaPaise = total - prevTotal,
            hasPrevious = prev.isNotEmpty(),
            previousLabel = if (p == InsightPeriod.MONTH) "last month" else "last week",
            foodChangePercent = foodChange,
            places = places,
            periodLabel = if (p == InsightPeriod.MONTH) Periods.monthName(now) else "Last 7 days",
            habitCount = habitCount,
            billCount = billCount,
        )
    }

    /** Buckets debit payments by weekday and part of day, and writes a one-line takeaway. */
    private fun heatmap(cur: List<Txn>, start: LocalDate, today: LocalDate): Triple<List<List<Int>>, String, List<List<Long>>> {
        val sums = Array(3) { LongArray(7) }
        cur.forEach { t ->
            val z = Instant.ofEpochMilli(t.occurredAt).atZone(Periods.zone())
            val day = z.dayOfWeek.value - 1
            val part = when (z.hour) {
                in 5..11 -> 0
                in 12..16 -> 1
                else -> 2
            }
            sums[part][day] += t.myPaise
        }
        val max = sums.maxOf { it.maxOrNull() ?: 0L }
        val levels = List(3) { part ->
            List(7) { day ->
                val v = sums[part][day]
                when {
                    v <= 0L || max <= 0L -> 0
                    v * 100 >= max * 75 -> 3
                    v * 100 >= max * 40 -> 2
                    else -> 1
                }
            }
        }
        val amounts = List(3) { part -> List(7) { day -> sums[part][day] } }
        if (max <= 0L) return Triple(levels, "Not enough payments yet to see a rhythm.", amounts)

        var bestPart = 0
        var bestDay = 0
        for (part in 0..2) for (day in 0..6) if (sums[part][day] > sums[bestPart][bestDay]) { bestPart = part; bestDay = day }

        var occurrences = 0
        var d = start
        while (!d.isAfter(today)) {
            if (d.dayOfWeek == DayOfWeek.of(bestDay + 1)) occurrences++
            d = d.plusDays(1)
        }
        val avg = sums[bestPart][bestDay] / occurrences.coerceAtLeast(1)
        val dayName = DayOfWeek.of(bestDay + 1).getDisplayName(TextStyle.FULL, Locale.getDefault())
        val partName = listOf("mornings", "middays", "evenings")[bestPart]
        val rounded = ((avg / 100 + 5) / 10) * 10 * 100
        return Triple(levels, "$dayName $partName are your busiest time, about ${Money.format(rounded)} on average.", amounts)
    }
}
