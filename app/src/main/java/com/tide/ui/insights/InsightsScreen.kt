package com.tide.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.domain.model.Money
import com.tide.ui.design.CardTone
import com.tide.ui.design.CategoryIcon
import com.tide.ui.design.Segmented
import com.tide.ui.design.Tide
import com.tide.ui.design.TideCard
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.home.SkeletonBlock
import kotlin.math.abs

/** Insights: where money goes, when it goes, and how this period compares. */
@Composable
fun InsightsScreen(onOpenHabits: () -> Unit, viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = Tide.colors
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 20.dp, bottom = bottom + 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text("Insights", style = TideText.screenTitle, color = c.ink) }
        item {
            Segmented(
                options = listOf("Month", "Week"),
                selectedIndex = if (state.period == InsightPeriod.MONTH) 0 else 1,
                onSelect = { viewModel.setPeriod(if (it == 0) InsightPeriod.MONTH else InsightPeriod.WEEK) },
            )
        }

        if (state.loading) {
            item { SkeletonBlock(Modifier.fillMaxWidth().height(190.dp), RoundedCornerShape(24.dp)) }
            item { SkeletonBlock(Modifier.fillMaxWidth().height(200.dp), RoundedCornerShape(24.dp)) }
            return@LazyColumn
        }

        item { CategoryCard(state) }
        item { RhythmCard(state) }
        item { CompareRow(state) }
        if (state.places.isNotEmpty()) item { PlacesCard(state) }
        item {
            TideCard(tone = CardTone.Soft, onClick = onOpenHabits) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TideIcon("spark", tint = c.accent)
                    Column(Modifier.weight(1f)) {
                        Text("What it has learned", style = TideText.title16, color = c.ink)
                        Text(
                            "${state.habitCount} ${if (state.habitCount == 1) "habit" else "habits"} and ${state.billCount} recurring ${if (state.billCount == 1) "bill" else "bills"}",
                            style = TideText.bodyText, color = c.ink2,
                        )
                    }
                    TideIcon("chev", tint = c.ink2, size = 18.dp)
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(state: InsightsUiState) {
    val c = Tide.colors
    val summary = if (state.slices.isEmpty()) "No spending in this period yet."
    else "Spending by category. " + state.slices.take(5).joinToString(". ") { "${it.label} ${it.percent} percent" }
    TideCard {
        if (state.slices.isEmpty()) {
            Text("Nothing spent yet", style = TideText.title16, color = c.ink)
            Text("Payments will show up here as they come in.", style = TideText.bodyText, color = c.ink2)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Donut(state.slices, state.totalPaise, summary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.slices.take(5).forEach { s ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c.category(s.category)))
                            Text(s.label, style = TideText.meta, color = c.ink2, modifier = Modifier.weight(1f))
                            Text("${s.percent}%", style = TideText.meta.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Donut(slices: List<Slice>, total: Long, description: String) {
    val c = Tide.colors
    Box(Modifier.size(136.dp).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2f
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = c.accentSoft, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arc, style = Stroke(stroke),
            )
            val sum = slices.sumOf { it.paise }.toFloat().coerceAtLeast(1f)
            var angle = -90f
            slices.forEach { s ->
                val sweep = s.paise / sum * 360f
                val gap = if (slices.size > 1) 2f else 0f
                drawArc(
                    color = c.category(s.category), startAngle = angle, sweepAngle = (sweep - gap).coerceAtLeast(1f),
                    useCenter = false, topLeft = Offset(inset, inset), size = arc, style = Stroke(stroke),
                )
                angle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Money.format(total), style = TideText.money24.copy(fontSize = 20.sp), color = c.ink)
            Text("spent", style = TideText.meta, color = c.ink3)
        }
    }
}

@Composable
private fun RhythmCard(state: InsightsUiState) {
    val c = Tide.colors
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val parts = listOf("Morning", "Midday", "Evening")
    fun levelColor(level: Int): Color = when (level) {
        0 -> c.paper2
        1 -> lerp(c.paper2, c.accent, 0.28f)
        2 -> lerp(c.paper2, c.accent, 0.58f)
        else -> c.accent
    }
    TideCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Spending rhythm", style = TideText.section, color = c.ink)
            Text("Day and time", style = TideText.meta, color = c.ink3)
        }
        Column(
            Modifier.fillMaxWidth().semantics { contentDescription = "Heatmap of spending by day and time of day. ${state.takeaway}" }
                .clearAndSetSemantics { contentDescription = "Heatmap of spending by day and time of day. ${state.takeaway}" },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.width(64.dp))
                days.forEach { d ->
                    Text(d, style = TideText.meta, color = c.ink3, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            parts.forEachIndexed { pi, part ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(part, style = TideText.meta, color = c.ink3, modifier = Modifier.width(64.dp))
                    for (di in 0..6) {
                        Box(
                            Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp))
                                .background(levelColor(state.heat[pi][di])),
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Quieter", style = TideText.meta, color = c.ink3)
            for (l in 0..3) Box(Modifier.size(width = 22.dp, height = 14.dp).clip(RoundedCornerShape(5.dp)).background(levelColor(l)))
            Text("Busier", style = TideText.meta, color = c.ink3)
        }
        Text(state.takeaway, style = TideText.bodyText, color = c.ink2)
    }
}

@Composable
private fun CompareRow(state: InsightsUiState) {
    val c = Tide.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TideCard(Modifier.weight(1f), tone = CardTone.Soft) {
            if (state.hasPrevious) {
                val sign = if (state.deltaPaise < 0) "−" else "+"
                Text("$sign${Money.format(abs(state.deltaPaise))}", style = TideText.money24, color = c.accent)
                Text("vs ${state.previousLabel}, overall", style = TideText.meta, color = c.ink2)
            } else {
                Text("No comparison yet", style = TideText.title16, color = c.ink)
                Text("Nothing from ${state.previousLabel} to compare with.", style = TideText.meta, color = c.ink2)
            }
        }
        TideCard(Modifier.weight(1f)) {
            val f = state.foodChangePercent
            if (f != null) {
                val sign = if (f < 0) "−" else "+"
                Text("Food $sign${abs(f)}%", style = TideText.money24, color = c.ink)
                Text(if (f < 0) "Less than ${state.previousLabel}" else "More than ${state.previousLabel}", style = TideText.meta, color = c.ink3)
            } else {
                Text("Food", style = TideText.money24, color = c.ink)
                Text("No data for ${state.previousLabel}", style = TideText.meta, color = c.ink3)
            }
        }
    }
}

@Composable
private fun PlacesCard(state: InsightsUiState) {
    val c = Tide.colors
    TideCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Top places", style = TideText.section, color = c.ink)
            Text(state.periodLabel, style = TideText.meta, color = c.ink3)
        }
        state.places.forEach { p ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryIcon(p.category, size = 32.dp)
                Column(Modifier.weight(1f)) {
                    Text(p.merchant, style = TideText.bodyStrong, color = c.ink)
                    Text("${p.count} ${if (p.count == 1) "payment" else "payments"}", style = TideText.meta, color = c.ink3)
                }
                Text(Money.format(p.paise), style = TideText.label, color = c.ink)
            }
        }
    }
}
