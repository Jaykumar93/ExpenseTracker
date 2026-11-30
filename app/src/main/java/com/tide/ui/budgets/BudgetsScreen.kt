package com.tide.ui.budgets

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.domain.model.Money
import com.tide.domain.money.CategoryState
import com.tide.ui.design.BadgePill
import com.tide.ui.design.CardTone
import com.tide.ui.design.CategoryIcon
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.IconCircleButton
import com.tide.ui.design.SwitchRow
import com.tide.ui.design.Tide
import com.tide.ui.design.TideCard
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTrack
import com.tide.ui.home.SkeletonBlock
import com.tide.ui.limit.LimitSheet
import com.tide.ui.nav.LocalToast

private data class LimitTarget(val category: String, val adding: Boolean)

/** Budgets: the month at a glance, a heads-up when something is over, and per-category limits. */
@Composable
fun BudgetsScreen(onOpenCategories: () -> Unit, viewModel: BudgetsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalToast.current
    val c = Tide.colors
    var limitTarget by remember { mutableStateOf<LimitTarget?>(null) }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 20.dp, bottom = bottom + 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Budgets", style = TideText.screenTitle, color = c.ink)
                IconCircleButton("sliders", "Categories and merchants", onOpenCategories)
            }
        }

        val month = state.month
        if (state.loading || month == null) {
            item { SkeletonBlock(Modifier.fillMaxWidth().height(180.dp), RoundedCornerShape(24.dp)) }
            items(3) { SkeletonBlock(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(24.dp)) }
            return@LazyColumn
        }

        item {
            TideCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${state.monthLabel} limit", style = TideText.bodyText, color = c.ink2)
                    Text("${month.daysLeft} days to go", style = TideText.bodyText, color = c.ink2)
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Money.format(month.leftPaise), style = TideText.money44, color = c.ink)
                    Text("left", style = TideText.bodyText, color = c.ink3, modifier = Modifier.padding(bottom = 6.dp))
                }
                TideTrack(month.progress, paceMarker = month.elapsedFraction, over = month.leftPaise < 0)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${Money.format(month.spentPaise)} of ${Money.format(state.monthBudgetPaise)}", style = TideText.bodyText, color = c.ink2)
                    Text("About ${Money.format(month.perDayPaise)} a day", style = TideText.bodyText, color = c.ink2)
                }
            }
        }

        state.headsUp?.let { h ->
            item {
                TideCard(tone = CardTone.Warn) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("A gentle heads-up", style = TideText.title16, color = c.warn)
                        TideIcon("alert", tint = c.warn)
                    }
                    Text(
                        "${h.over.name} is ${Money.format(h.overByPaise)} over. ${h.spare.name} has ${Money.format(h.spareByPaise)} to spare.",
                        style = TideText.bodyText, color = c.warn,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CtaButton(
                            "Move ${Money.format(SHIFT_AMOUNT_PAISE)} to ${h.over.name}",
                            {
                                viewModel.shift(from = h.spare.name, to = h.over.name)
                                toast("Moved ${Money.format(SHIFT_AMOUNT_PAISE)} from ${h.spare.name} to ${h.over.name}")
                            },
                            Modifier.weight(1f), warn = true,
                        )
                        GhostButton("Keep as is", viewModel::keepAsIs, Modifier.weight(1f))
                    }
                }
            }
        }

        items(state.rows, key = { it.name }) { row ->
            val over = row.state == CategoryState.OVER
            TideCard(onClick = { limitTarget = LimitTarget(row.name, adding = false) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CategoryIcon(row.name, size = 32.dp)
                    Column(Modifier.weight(1f)) {
                        Text(row.name, style = TideText.bodyStrong, color = c.ink)
                        Text("${Money.format(row.spentPaise)} of ${Money.format(row.limitPaise)}", style = TideText.meta, color = c.ink3)
                    }
                    when (row.state) {
                        CategoryState.OVER -> BadgePill("Over by ${Money.format(row.spentPaise - row.limitPaise)}", warn = true)
                        CategoryState.CLOSE -> BadgePill("Close to limit", warn = true)
                        CategoryState.ON_TRACK -> BadgePill("On track")
                    }
                }
                TideTrack(row.progress, over = over, paceMarker = month.elapsedFraction)
            }
        }

        item {
            GhostButton("Add category limit", { limitTarget = LimitTarget("Food", adding = true) }, Modifier.fillMaxWidth(), icon = "plus")
        }

        item {
            TideGroup {
                SwitchRow(
                    title = "Carry over what is left",
                    subtitle = "Unspent money in a category moves to next month.",
                    checked = state.rollover,
                    onChange = viewModel::setRollover,
                )
            }
        }
    }

    limitTarget?.let { t ->
        LimitSheet(category = t.category, adding = t.adding, onDismiss = { limitTarget = null })
    }
}
