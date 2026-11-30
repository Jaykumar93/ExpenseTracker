package com.tide.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.tide.domain.model.Money
import com.tide.domain.model.Txn
import com.tide.ui.design.BadgePill
import com.tide.ui.design.CategoryIcon
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.Tide
import com.tide.ui.design.TideCard
import com.tide.ui.design.TideText
import com.tide.ui.design.formatTime

/**
 * A payment waiting for a category. With a guess it offers Confirm and Change;
 * without one it asks the user to choose. Used on Home and in the Activity review queue.
 */
@Composable
fun TagCard(txn: Txn, onConfirm: () -> Unit, onChange: () -> Unit, modifier: Modifier = Modifier) {
    val c = Tide.colors
    val guess = txn.guessCategory
    TideCard(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIcon(guess)
            Column(Modifier.weight(1f)) {
                Text(txn.merchant, style = TideText.bodyStrong, color = c.ink)
                Text(
                    "${Periods.relativeDay(txn.occurredAt)}, ${formatTime(txn.occurredAt)}",
                    style = TideText.meta, color = c.ink3,
                )
            }
            Text(Money.format(txn.amountPaise), style = TideText.label, color = c.ink)
        }
        if (guess != null) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    buildAnnotatedString {
                        append("Looks like ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(guess) }
                    },
                    style = TideText.bodyText, color = c.ink2,
                )
                BadgePill("${txn.confidence}% sure", warn = txn.confidence < 70)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CtaButton("Confirm", onConfirm, Modifier.weight(1f))
                GhostButton("Change", onChange, Modifier.weight(1f))
            }
        } else {
            Text("No guess yet.", style = TideText.bodyText, color = c.ink3)
            CtaButton("Choose a category", onChange, Modifier.fillMaxWidth())
        }
    }
}
