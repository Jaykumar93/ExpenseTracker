package com.tide.ui.capture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tide.domain.model.Money
import com.tide.domain.model.Spread
import com.tide.domain.model.SpreadChoice
import com.tide.ui.common.ChipFlow
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideText

/**
 * "Spread across days?" control for the cards. A monthly bill or a big grocery run can count a little each
 * day instead of all on the day it was paid. [totalPaise] is what counts for you (your share if split).
 */
@Composable
fun SpreadRow(totalPaise: Long, choice: SpreadChoice, onChoice: (SpreadChoice) -> Unit, modifier: Modifier = Modifier) {
    val c = Tide.colors
    val info = choice.resolve(System.currentTimeMillis())
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Spread across days?", style = TideText.bodyStrong, color = c.ink)
        Text(
            if (info == null || totalPaise <= 0) "A monthly bill or a big grocery run? Spread it so one day isn't hit."
            else "About ${Money.format(Spread.perDay(totalPaise, info.second))} a day for ${info.second} days.",
            style = TideText.meta, color = if (info != null) c.accent else c.ink3,
        )
        ChipFlow {
            listOf(SpreadChoice.NONE, SpreadChoice.THIS_MONTH, SpreadChoice.NEXT_30).forEach { option ->
                TideChip(option.label, selected = option == choice, onClick = { onChoice(option) })
            }
        }
    }
}
