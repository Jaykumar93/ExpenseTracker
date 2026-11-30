package com.tide.ui.capture

import com.tide.domain.model.SpreadChoice
import com.tide.domain.model.Split
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tide.capture.CaptureEvent
import com.tide.domain.model.Categories
import com.tide.domain.model.Money
import com.tide.domain.model.Source
import com.tide.ui.common.ChipFlow
import com.tide.ui.common.TideTextField
import com.tide.ui.design.CategoryIcon
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.Pill
import com.tide.ui.design.SheetShape
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.rememberReduceMotion

private val BASE_CATEGORIES = listOf("Food", "Groceries", "Transport", "Bills")
private val PillShape = RoundedCornerShape(28.dp)

/**
 * The capture card shown over another app when a payment needs a tag.
 * Self-contained and plain-parameter so it can be drawn inside an overlay window.
 * The caller supplies TideTheme. [onNoteOpened] lets an overlay window become focusable for the keyboard.
 */
@Composable
fun CaptureCardContent(
    event: CaptureEvent,
    onSave: (category: String, note: String, people: Int, spread: SpreadChoice) -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
    onNoteOpened: () -> Unit = {},
) {
    val c = Tide.colors
    val suggested = event.suggestedCategory ?: "Food"
    var cat by remember(event.txnId) { mutableStateOf(suggested) }
    var showAll by remember(event.txnId) { mutableStateOf(false) }
    var noteOpen by remember(event.txnId) { mutableStateOf(false) }
    var people by remember(event.txnId) { mutableIntStateOf(1) }
    var spread by remember(event.txnId) { mutableStateOf(SpreadChoice.NONE) }
    var note by remember(event.txnId) { mutableStateOf("") }
    val expanded = showAll || cat !in BASE_CATEGORIES
    val list = if (expanded) Categories.ALL else BASE_CATEGORIES

    val sourceKind = when (event.source) {
        Source.SMS -> "Bank message"
        Source.NOTIFICATION -> "Payment app alert"
        Source.MANUAL -> "Added by hand"
    }
    val why = if (cat == suggested) {
        event.reason ?: "Looks like $suggested."
    } else {
        "You picked $cat. It will remember this for ${event.merchant}."
    }

    Column(
        modifier.fillMaxWidth().clip(SheetShape).background(c.card).border(1.dp, c.line, SheetShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                TideIcon("msg", tint = c.ink3, size = 16.dp)
                Text(event.sourceLabel, style = TideText.meta, color = c.ink3)
            }
            Box(
                Modifier.heightIn(min = 48.dp).clip(Pill)
                    .semantics { role = Role.Button }
                    .clickable(onClick = onLater).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Later", style = TideText.bodyStrong, color = c.ink2) }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(event.merchant, style = TideText.section, color = c.ink)
                Text(sourceKind, style = TideText.meta, color = c.ink3)
            }
            Text(Money.format(event.amountPaise), style = TideText.money44, color = c.ink)
        }

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.accentSoft).padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) { Text(why, style = TideText.bodyStrong, color = c.accent) }

        ChipFlow {
            list.forEach { name ->
                TideChip(name, selected = name == cat, onClick = { cat = name })
            }
            if (!expanded) TideChip("More", selected = false, onClick = { showAll = true })
        }

        SplitRow(amountPaise = event.amountPaise, people = people, onPeople = { people = it })
        SpreadRow(
            totalPaise = Split.equalShare(event.amountPaise, people) ?: event.amountPaise,
            choice = spread, onChoice = { spread = it },
        )

        if (noteOpen) {
            TideTextField(value = note, onValueChange = { note = it }, label = "Note", placeholder = "Team lunch")
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CtaButton("Save as $cat", onClick = { onSave(cat, note.trim(), people, spread) }, modifier = Modifier.weight(2f), height = 56.dp)
            if (!noteOpen) {
                GhostButton(
                    "Note", onClick = { noteOpen = true; onNoteOpened() }, modifier = Modifier.weight(1f),
                    icon = "edit", height = 56.dp,
                )
            }
        }

        CountdownBar(key = event.txnId)
    }
}

/** Thin bar that runs down over 20 seconds, when the card will move itself to the review list. */
@Composable
private fun CountdownBar(key: Long) {
    val c = Tide.colors
    val reduce = rememberReduceMotion()
    if (reduce) return
    val progress = remember(key) { Animatable(1f) }
    LaunchedEffect(key) { progress.animateTo(0f, tween(durationMillis = 20_000, easing = LinearEasing)) }
    Box(Modifier.fillMaxWidth().height(3.dp).clip(Pill).background(c.line)) {
        Box(Modifier.fillMaxWidth(progress.value).height(3.dp).background(c.ink))
    }
}

/**
 * The small banner for a payment that was confident enough to save on its own.
 * Offers Undo. Self-contained so it can be drawn inside an overlay window.
 */
@Composable
fun AutoSavedPill(
    event: CaptureEvent,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Tide.colors
    val cat = event.suggestedCategory ?: "Other"
    Row(
        modifier.fillMaxWidth().clip(PillShape).background(c.card).border(1.dp, c.line, PillShape)
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(event.suggestedCategory, size = 40.dp)
        Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text("Saved as $cat", style = TideText.label, color = c.ink)
            Text("${Money.format(event.amountPaise)} · ${event.merchant}", style = TideText.meta, color = c.ink3)
        }
        TideChip("Undo", selected = false, onClick = onUndo)
    }
}

