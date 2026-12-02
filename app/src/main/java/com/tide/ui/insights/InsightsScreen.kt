package com.tide.ui.insights

import androidx.compose.runtime.LaunchedEffect
import com.tide.ui.design.TideMotion
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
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
    var selected by remember { mutableStateOf<Int?>(null) }
    TideCard {
        if (state.slices.isEmpty()) {
            Text("Nothing spent yet", style = TideText.title16, color = c.ink)
            Text("Payments will show up here as they come in.", style = TideText.bodyText, color = c.ink2)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Donut(state.slices, state.totalPaise, summary, selected) { selected = if (selected == it) null else it }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.slices.take(5).forEachIndexed { i, s ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 32.dp).clip(RoundedCornerShape(8.dp))
                                .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = "${s.label}, ${Money.format(s.paise)}, ${s.percent} percent" }
                                .clickable { selected = if (selected == i) null else i },
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c.category(s.category)))
                            Text(s.label, style = TideText.meta, color = if (selected == i) c.ink else c.ink2, modifier = Modifier.weight(1f))
                            Text(
                                if (selected == i) Money.format(s.paise) else "${s.percent}%",
                                style = TideText.meta.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Donut(slices: List<Slice>, total: Long, description: String, selected: Int?, onPick: (Int) -> Unit) {
    val c = Tide.colors
    val chosen = selected?.let { slices.getOrNull(it) }
    val reveal = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(slices) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, androidx.compose.animation.core.tween(TideMotion.Slow + 200, easing = TideMotion.Out))
    }
    Box(
        Modifier.size(136.dp).semantics { contentDescription = description }
            .pointerInput(slices) {
                detectTapGestures { tap ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = tap.x - cx
                    val dy = tap.y - cy
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                    val outer = size.width / 2f
                    if (dist < outer * 0.45f || dist > outer * 1.05f) return@detectTapGestures
                    // Angle measured clockwise from the top, the way the slices are drawn.
                    var deg = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat() + 90f
                    if (deg < 0f) deg += 360f
                    val sum = slices.sumOf { it.paise }.toFloat().coerceAtLeast(1f)
                    var from = 0f
                    slices.forEachIndexed { i, s ->
                        val sweep = s.paise / sum * 360f
                        if (deg >= from && deg < from + sweep) { onPick(i); return@detectTapGestures }
                        from += sweep
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2f + 3.dp.toPx()
            val arc = Size(size.width - 2 * inset, size.height - 2 * inset)
            drawArc(
                color = c.accentSoft, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arc, style = Stroke(stroke),
            )
            val sum = slices.sumOf { it.paise }.toFloat().coerceAtLeast(1f)
            var angle = -90f
            slices.forEachIndexed { i, s ->
                val full = s.paise / sum * 360f
                val sweep = full * reveal.value
                val gap = if (slices.size > 1) 2f else 0f
                val dim = selected != null && selected != i
                drawArc(
                    color = c.category(s.category).copy(alpha = if (dim) 0.35f else 1f),
                    startAngle = angle, sweepAngle = (sweep - gap * reveal.value).coerceAtLeast(if (reveal.value > 0.01f) 1f else 0f),
                    useCenter = false, topLeft = Offset(inset, inset), size = arc,
                    style = Stroke(if (selected == i) stroke + 5.dp.toPx() else stroke),
                )
                angle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Money.format(chosen?.paise ?: total), style = TideText.money24.copy(fontSize = 20.sp), color = c.ink, maxLines = 1)
            Text(chosen?.label ?: "spent", style = TideText.meta, color = c.ink3, maxLines = 1)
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
    var cell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val fullDays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    TideCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Spending rhythm", style = TideText.section, color = c.ink)
            Text("Day and time", style = TideText.meta, color = c.ink3)
        }
        Column(
            Modifier.fillMaxWidth(),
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
                        val isPicked = cell == (pi to di)
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp))
                                .background(levelColor(state.heat[pi][di]))
                                .then(if (isPicked) Modifier.border(2.dp, c.ink, RoundedCornerShape(8.dp)) else Modifier)
                                .semantics { role = Role.Button; contentDescription = "${fullDays[di]} ${parts[pi].lowercase()}, ${Money.format(state.heatPaise[pi][di])}" }
                                .clickable { cell = if (isPicked) null else pi to di },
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
        val picked = cell
        Text(
            if (picked != null) "${fullDays[picked.second]} ${parts[picked.first].lowercase()}: ${Money.format(state.heatPaise[picked.first][picked.second])}"
            else "Tap a square to see the amount",
            style = TideText.meta, color = if (picked != null) c.ink else c.ink3,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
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
