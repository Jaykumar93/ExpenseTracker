package com.tide.ui.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tide.domain.model.Money
import com.tide.domain.model.Split
import com.tide.ui.design.Tide
import com.tide.ui.design.TideText
import com.tide.ui.design.TileShape

/**
 * "Split with others" control: how many people shared the payment. With 1 person nothing is split.
 * Shows your share so it is clear what counts toward your spending. [amountPaise] is the full payment.
 */
@Composable
fun SplitRow(amountPaise: Long, people: Int, onPeople: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Tide.colors
    val share = Split.equalShare(amountPaise, people)
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Paid for a group?", style = TideText.bodyStrong, color = c.ink)
            Text(
                when {
                    people <= 1 -> "Split it to count only your share."
                    share == null -> "Enter an amount to see your share."
                    else -> "Your share ${Money.format(share)}. ${Money.format(amountPaise - share)} owed to you."
                },
                style = TideText.meta, color = if (people > 1) c.accent else c.ink3,
            )
        }
        StepButton("minus", "Fewer people", enabled = people > 1) { onPeople(people - 1) }
        Text(
            "$people",
            style = TideText.title16, color = c.ink, textAlign = TextAlign.Center,
            modifier = Modifier.size(width = 28.dp, height = 24.dp)
                .semantics { contentDescription = "$people people" },
        )
        StepButton("plus", "More people", enabled = people < Split.MAX_PEOPLE) { onPeople(people + 1) }
    }
}

@Composable
private fun StepButton(kind: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Tide.colors
    Box(
        Modifier.size(48.dp).clip(TileShape).background(c.paper)
            .semantics { role = Role.Button; contentDescription = label }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (kind == "plus") "+" else "−",
            style = TideText.title16, color = if (enabled) c.ink else c.ink3,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}
