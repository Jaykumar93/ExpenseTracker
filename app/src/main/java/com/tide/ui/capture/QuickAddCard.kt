package com.tide.ui.capture

import com.tide.domain.model.SpreadChoice
import com.tide.domain.model.Split
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tide.domain.model.Categories
import com.tide.domain.model.Money
import com.tide.ui.common.TideTextField
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.SheetShape
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TileShape

private val PAD_KEYS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0", "del")

/**
 * Small manual-entry card: amount pad, category, save. No text field, so it works inside a
 * non-focusable overlay window with no keyboard. The caller supplies TideTheme.
 */
@Composable
fun QuickAddCard(
    onSave: (rupees: Long, category: String, note: String, people: Int, spread: SpreadChoice) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onNoteOpened: () -> Unit = {},
) {
    val c = Tide.colors
    var digits by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food") }
    var showError by remember { mutableStateOf(false) }
    var noteOpen by remember { mutableStateOf(false) }
    var people by remember { mutableIntStateOf(1) }
    var spread by remember { mutableStateOf(SpreadChoice.NONE) }
    var note by remember { mutableStateOf("") }
    val rupees = digits.toLongOrNull() ?: 0L

    fun press(key: String) {
        showError = false
        digits = if (key == "del") digits.dropLast(1) else (digits + key).trimStart('0').take(7)
    }

    Column(
        modifier.fillMaxWidth().clip(SheetShape).background(c.card).border(1.dp, c.line, SheetShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Quick add", style = TideText.section, color = c.ink)
            Box(
                Modifier.heightIn(min = 48.dp).clip(TileShape)
                    .semantics { contentDescription = "Close"; role = Role.Button }
                    .clickable(onClick = onClose).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { TideIcon("x", tint = c.ink) }
        }

        Text(
            Money.format(Money.paise(rupees)),
            style = TideText.money44,
            color = if (rupees == 0L) c.ink3 else c.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Amount ${Money.format(Money.paise(rupees))}"
            },
        )
        Text(
            if (showError) "Enter an amount first" else "",
            style = TideText.meta, color = c.warn, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().heightIn(min = 16.dp).semantics { liveRegion = LiveRegionMode.Assertive },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PAD_KEYS.chunked(3).forEach { rowKeys ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowKeys.forEach { k -> QuickPadKey(k, Modifier.weight(1f)) { press(k) } }
                }
            }
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Categories.ALL.forEach { name -> TideChip(name, selected = name == category, onClick = { category = name }) }
        }

        SplitRow(amountPaise = Money.paise(rupees), people = people, onPeople = { people = it })
        SpreadRow(
            totalPaise = Split.equalShare(Money.paise(rupees), people) ?: Money.paise(rupees),
            choice = spread, onChoice = { spread = it },
        )

        if (noteOpen) {
            TideTextField(value = note, onValueChange = { note = it }, label = "Note", placeholder = "Optional, for example Team lunch")
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CtaButton(
                text = "Save as $category",
                height = 56.dp,
                modifier = Modifier.weight(2f),
                onClick = { if (rupees <= 0L) showError = true else onSave(rupees, category, note.trim(), people, spread) },
            )
            if (!noteOpen) {
                GhostButton("Note", onClick = { noteOpen = true; onNoteOpened() }, modifier = Modifier.weight(1f), icon = "edit", height = 56.dp)
            }
        }
    }
}

@Composable
private fun QuickPadKey(key: String, modifier: Modifier, onPress: () -> Unit) {
    val c = Tide.colors
    Box(
        modifier.heightIn(min = 52.dp).clip(TileShape).background(c.paper)
            .semantics { role = Role.Button; contentDescription = if (key == "del") "Delete" else key }
            .clickable(onClick = onPress),
        contentAlignment = Alignment.Center,
    ) {
        if (key == "del") TideIcon("back", tint = c.ink) else Text(key, style = TideText.title16.copy(fontSize = 20.sp), color = c.ink)
    }
}
