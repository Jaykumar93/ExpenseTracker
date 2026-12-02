package com.tide.ui.nav

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import com.tide.ui.design.TideMotion
import com.tide.ui.design.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tide.ui.design.Tide
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText

private data class NavItem(val base: String, val icon: String, val label: String)

private val ITEMS = listOf(
    NavItem(Routes.HOME, "home", "Home"),
    NavItem(Routes.ACTIVITY_BASE, "list", "Activity"),
    NavItem("add", "plus", "Add"),
    NavItem(Routes.BUDGETS, "target", "Budgets"),
    NavItem(Routes.INSIGHTS, "chart", "Insights"),
)

/** Floating five-slot nav: Home, Activity, a raised Add button, Budgets, Insights. */
@Composable
fun TideBottomNav(
    currentBase: String?,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Tide.colors
    val shape = RoundedCornerShape(36.dp)
    Row(
        modifier.fillMaxWidth().height(72.dp).clip(shape).background(c.card).border(1.dp, c.line, shape).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ITEMS.forEach { item ->
            if (item.base == "add") {
                val addSource = remember { MutableInteractionSource() }
                Box(
                    Modifier.pressScale(addSource, 0.92f).size(56.dp).clip(CircleShape).background(c.accent)
                        .semantics { contentDescription = "Add expense"; role = Role.Button }
                        .clickable(interactionSource = addSource, indication = LocalIndication.current, onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) { TideIcon("plus", tint = c.onAccent) }
            } else {
                val selected = currentBase == item.base
                val tint by animateColorAsState(if (selected) c.accent else c.ink3, tween(TideMotion.Standard), label = "navTint")
                val tabSource = remember { MutableInteractionSource() }
                Column(
                    Modifier.weight(1f).pressScale(tabSource, 0.94f).height(56.dp).clip(RoundedCornerShape(28.dp))
                        .semantics { role = Role.Tab; this.selected = selected }
                        .clickable(interactionSource = tabSource, indication = LocalIndication.current) { onSelect(item.base) }.padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    TideIcon(item.icon, tint = tint)
                    Text(
                        item.label,
                        style = if (selected) TideText.meta.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) else TideText.meta,
                        color = tint,
                    )
                }
            }
        }
    }
}

@Suppress("unused")
private val keepPadding = Modifier.padding(0.dp)
