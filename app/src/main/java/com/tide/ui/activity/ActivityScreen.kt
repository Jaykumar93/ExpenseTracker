package com.tide.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.domain.model.Categories
import com.tide.domain.model.Money
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import com.tide.ui.common.CategoryPickSheet
import com.tide.ui.design.CardTone
import com.tide.ui.design.CtaButton
import com.tide.ui.design.FieldLabel
import com.tide.ui.design.GhostButton
import com.tide.ui.design.IconCircleButton
import com.tide.ui.design.Tide
import com.tide.ui.design.TideCard
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TxnRow
import com.tide.ui.design.formatTime
import com.tide.ui.home.Periods
import com.tide.ui.home.SkeletonBlock
import com.tide.ui.home.TagCard
import com.tide.ui.nav.LocalToast
import com.tide.ui.nav.Routes

private const val NEEDS = Routes.FILTER_NEEDS_TAGGING
private const val ALL = Routes.FILTER_ALL

/** Activity: every payment grouped by day, with search, filters and the review queue. */
@Composable
fun ActivityScreen(
    initialFilter: String,
    onOpenTxn: (Long) -> Unit,
    onAddExpense: () -> Unit,
    viewModel: ActivityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalToast.current
    val c = Tide.colors

    var filter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var changeTarget by remember { mutableStateOf<Txn?>(null) }

    val needsCount = state.txns.count { it.status != TxnStatus.OK }
    val filters = listOf(ALL, NEEDS) + Categories.ALL
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = top + 20.dp, bottom = bottom + 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Activity", style = TideText.screenTitle, color = c.ink)
                IconCircleButton(
                    icon = if (searching) "x" else "search",
                    label = if (searching) "Close search" else "Search payments",
                    onClick = { searching = !searching; if (!searching) query = "" },
                )
            }
        }

        if (searching) {
            item { SearchField(query, { query = it }, Modifier.padding(horizontal = 20.dp)) }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filters) { f ->
                    val label = if (f == NEEDS) "Needs tagging $needsCount" else f
                    TideChip(label, selected = filter == f, onClick = { filter = f })
                }
            }
        }

        if (state.loading) {
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(4) { SkeletonBlock(Modifier.fillMaxWidth().heightIn(min = 64.dp)) }
                }
            }
            return@LazyColumn
        }

        if (filter == NEEDS) {
            val queue = state.txns.filter { it.status != TxnStatus.OK }
            items(state.unreadable, key = { "u${it.id}" }) { u ->
                TideCard(Modifier.padding(horizontal = 20.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.clip(RoundedCornerShape(16.dp)).background(c.paper2).padding(13.dp),
                        ) { TideIcon("alert", tint = c.ink3) }
                        Column(Modifier.weight(1f)) {
                            Text("Couldn't read 1 message", style = TideText.title16, color = c.ink)
                            Text(
                                "From ${u.sender} at ${formatTime(u.receivedAt)}." +
                                    (u.amountPaise?.let { " We found an amount of ${Money.format(it)} but no merchant." } ?: ""),
                                style = TideText.meta, color = c.ink3,
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CtaButton("Add by hand", onAddExpense, Modifier.weight(1f))
                        GhostButton("Ignore", { viewModel.dismissUnreadable(u.id) }, Modifier.weight(1f))
                    }
                }
            }
            if (queue.isEmpty() && state.unreadable.isEmpty()) {
                item {
                    TideCard(Modifier.padding(horizontal = 20.dp), tone = CardTone.Soft) {
                        Text("All caught up", style = TideText.title16, color = c.accent)
                        Text("Nothing is waiting for a category.", style = TideText.bodyText, color = c.ink2)
                    }
                }
            }
            items(queue, key = { "q${it.id}" }) { t ->
                TagCard(
                    txn = t,
                    modifier = Modifier.padding(horizontal = 20.dp),
                    onConfirm = {
                        viewModel.confirm(t.id)
                        toast("${t.merchant} saved to ${t.guessCategory ?: "a category"}")
                    },
                    onChange = { changeTarget = t },
                )
            }
        } else {
            val q = query.trim().lowercase()
            val list = state.txns.filter { t ->
                (filter == ALL || (t.status == TxnStatus.OK && t.category == filter)) &&
                    (q.isEmpty() || (t.merchant + " " + (t.displayCategory ?: "")).lowercase().contains(q))
            }
            if (list.isEmpty()) {
                item {
                    TideCard(Modifier.padding(horizontal = 20.dp), tone = CardTone.Soft) {
                        Text(if (state.txns.isEmpty()) "No payments yet" else "No payments found", style = TideText.title16, color = c.ink)
                        Text(
                            if (state.txns.isEmpty()) "Add an expense, or turn on capture so payments appear on their own."
                            else "Try another word or clear the filter.",
                            style = TideText.bodyText, color = c.ink2,
                        )
                    }
                }
            } else {
                val now = System.currentTimeMillis()
                val groups = list.groupBy { Periods.toDate(it.occurredAt) }
                groups.forEach { (date, rows) ->
                    val first = rows.first().occurredAt
                    item(key = "d$date") {
                        Text(
                            Periods.relativeDay(first, now).uppercase(),
                            style = TideText.meta, color = c.ink3,
                            modifier = Modifier.padding(horizontal = 24.dp).semantics { contentDescription = Periods.relativeDay(first, now) },
                        )
                    }
                    items(rows, key = { "t${it.id}" }) { t ->
                        TxnRow(
                            txn = t,
                            onClick = { onOpenTxn(t.id) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                            onConfirm = {
                                viewModel.confirm(t.id)
                                toast("${t.merchant} saved to ${t.guessCategory ?: "a category"}")
                            },
                        )
                    }
                }
            }
        }
    }

    changeTarget?.let { t ->
        CategoryPickSheet(
            title = "Choose a category",
            subtitle = "${t.merchant} · ${Money.format(t.amountPaise)}",
            onPick = { cat ->
                viewModel.setCategory(t.id, cat)
                toast("${t.merchant} saved to $cat")
                changeTarget = null
            },
            onDismiss = { changeTarget = null },
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Tide.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try { focus.requestFocus() } catch (_: Exception) { }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel("Search payments")
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TideText.bodyText.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(c.paper)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text("For example, Swiggy or Food", style = TideText.bodyText, color = c.ink3)
                    inner()
                }
            },
        )
    }
}
