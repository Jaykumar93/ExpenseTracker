package com.tide.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tide.domain.model.Categories
import com.tide.ui.design.GhostButton
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideSheet
import com.tide.ui.design.TideText

/** A bottom sheet to choose one category. Used from the review queue and Home. */
@Composable
fun CategoryPickSheet(
    title: String,
    subtitle: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Tide.colors
    TideSheet(onDismiss) {
        Column {
            Text(title, style = TideText.section, color = c.ink)
            Text(subtitle, style = TideText.meta, color = c.ink3)
        }
        ChipFlow {
            Categories.ALL.forEach { name ->
                TideChip(text = name, selected = false, onClick = { onPick(name) }, icon = com.tide.ui.design.TideIcons.forCategory(name))
            }
        }
        GhostButton("Cancel", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}
