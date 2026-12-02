package com.tide.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.tide.ui.design.TideMotion
import com.tide.ui.design.animateMoneyAsState
import com.tide.ui.design.enterOnce
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.capture.Permissions
import com.tide.domain.model.Money
import com.tide.domain.model.Txn
import com.tide.domain.money.PaceStatus
import com.tide.ui.common.CategoryPickSheet
import com.tide.ui.design.CardTone
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.IconCircleButton
import com.tide.ui.design.SectionHeader
import com.tide.ui.design.StatusChip
import com.tide.ui.design.Tide
import com.tide.ui.design.TideCard
import com.tide.ui.design.TideGauge
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTrack
import com.tide.ui.design.TxnRow
import com.tide.ui.nav.LocalToast
import androidx.compose.foundation.background as bg

/** Home: the tide, today's pace, payments to tag, and today's list. */
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenTxn: (Long) -> Unit,
    onOpenHabits: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onAddExpense: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalToast.current
    val ctx = LocalContext.current
    val c = Tide.colors

    LaunchedEffect(Unit) { viewModel.messages.collect { toast(it) } }

    var changeTarget by remember { mutableStateOf<Txn?>(null) }
    var captureOff by remember { mutableStateOf(false) }
    var bannerDismissed by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        captureOff = !Permissions.smsGranted(ctx) && !Permissions.listenerEnabled(ctx)
        onPauseOrDispose { }
    }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 20.dp, bottom = bottom + 128.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (state.loading || state.day == null) {
            item { HomeSkeleton() }
            return@LazyColumn
        }
        val day = state.day!!

        item {
            HomeHeader(
                greeting = (if (state.empty) "Welcome" else Periods.greeting(state.now)) + (if (state.userName.isNotBlank()) ", ${state.userName}" else ""),
                dateLine = Periods.dateLine(state.now),
                hasToTag = state.tagCount > 0,
                onSettings = onOpenSettings,
                onBell = onOpenReview,
            )
        }

        if (captureOff && !bannerDismissed) {
            item {
                TideCard(tone = CardTone.Warn) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Capture is off", style = TideText.title16, color = c.warn)
                        TideIcon("alert", tint = c.warn)
                    }
                    Text(
                        "Payments are not being picked up on their own. Turn on SMS or notification access, or keep adding expenses by hand.",
                        style = TideText.bodyText, color = c.warn,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CtaButton("Turn on", onOpenOnboarding, Modifier.weight(1f), warn = true)
                        GhostButton("Not now", { bannerDismissed = true }, Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().enterOnce(0), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TideGauge(
                    level = day.level,
                    paceLevel = day.paceLevel,
                    amountText = Money.format(animateMoneyAsState(day.leftPaise)),
                    caption = "left to spend today",
                    description = "${Money.format(day.leftPaise)} left of ${Money.format(state.dayBudgetPaise)} today. ${day.paceText}.",
                )
                StatusChip(day.paceText, over = day.status == PaceStatus.OVER)
                Text(
                    "${Money.format(state.spentTodayPaise)} spent of ${Money.format(state.dayBudgetPaise)}",
                    style = TideText.bodyText, color = c.ink3,
                )
                if (state.carryOn) {
                    val carry = state.carryPaise
                    Text(
                        when {
                            carry > 0 -> "Includes ${Money.format(carry)} carried over from earlier days"
                            carry < 0 -> "${Money.format(-carry)} less today because of earlier overspending"
                            else -> "Nothing carried over so far this month"
                        },
                        style = TideText.meta, color = if (carry < 0) c.warn else c.ink3,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }

        if (state.empty) {
            item {
                TideCard(tone = CardTone.Soft) {
                    Text("Start your first month", style = TideText.section, color = c.ink)
                    Text(
                        "Add an expense by hand, or let payments appear on their own once capture is on.",
                        style = TideText.bodyText, color = c.ink2,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CtaButton("Add expense", onAddExpense, Modifier.weight(1f))
                        GhostButton("Turn on capture", onOpenOnboarding, Modifier.weight(1f))
                    }
                }
            }
            return@LazyColumn
        }

        item { Box(Modifier.enterOnce(1)) { WeekCard(state) } }

        if (state.tagCount > 0) {
            item {
                SectionHeader(
                    "Needs a quick tag",
                    action = if (state.tagCount > 2) "See all ${state.tagCount}" else "See all",
                    onAction = onOpenReview,
                )
            }
            items(state.tagCards.size) { i ->
                val t = state.tagCards[i]
                TagCard(
                    txn = t,
                    onConfirm = {
                        viewModel.confirm(t.id)
                        toast("${t.merchant} saved to ${t.guessCategory ?: "a category"}")
                    },
                    onChange = { changeTarget = t },
                )
            }
        } else {
            item {
                TideCard(tone = CardTone.Soft) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TideIcon("check", tint = c.accent)
                        Column {
                            Text("All caught up", style = TideText.title16, color = c.accent)
                            Text("Nothing waiting for a category", style = TideText.meta, color = c.ink2)
                        }
                    }
                }
            }
        }

        if (state.owedPaise > 0) {
            item {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Owed to you", style = TideText.bodyStrong, color = c.ink)
                    Text(Money.format(state.owedPaise), style = TideText.label, color = c.accent)
                }
            }
        }

        state.habitLine?.let { line ->
            item {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpenHabits).padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TideIcon("spark", tint = c.accent)
                    Text(line, style = TideText.bodyText, color = c.ink2)
                }
            }
        }

        items(state.unreadable.size) { i ->
            val u = state.unreadable[i]
            TideCard {
                Text("Couldn't read 1 message", style = TideText.title16, color = c.ink)
                Text(
                    "From ${u.sender} at ${com.tide.ui.design.formatTime(u.receivedAt)}. Add it by hand, or ignore it.",
                    style = TideText.bodyText, color = c.ink3,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CtaButton("Add by hand", onAddExpense, Modifier.weight(1f))
                    GhostButton("Ignore", { viewModel.dismissUnreadable(u.id) }, Modifier.weight(1f))
                }
            }
        }

        item { SectionHeader("Today", action = "See all", onAction = onOpenActivity) }
        if (state.todayTxns.isEmpty()) {
            item { Text("Nothing yet today.", style = TideText.bodyText, color = c.ink3, modifier = Modifier.padding4()) }
        } else {
            items(state.todayTxns.size) { i ->
                val t = state.todayTxns[i]
                TxnRow(
                    txn = t,
                    onClick = { onOpenTxn(t.id) },
                    onConfirm = {
                        viewModel.confirm(t.id)
                        toast("${t.merchant} saved to ${t.guessCategory ?: "a category"}")
                    },
                )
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

private fun Modifier.padding4(): Modifier = this.then(Modifier.padding(horizontal = 4.dp, vertical = 12.dp))

@Composable
private fun HomeHeader(greeting: String, dateLine: String, hasToTag: Boolean, onSettings: () -> Unit, onBell: () -> Unit) {
    val c = Tide.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(dateLine, style = TideText.bodyText, color = c.ink3)
            Text(greeting, style = TideText.screenTitle, color = c.ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconCircleButton("gear", "Settings", onSettings)
            IconCircleButton("bell", if (hasToTag) "Payments to review, some waiting" else "Payments to review", onBell, badge = hasToTag)
        }
    }
}

@Composable
private fun WeekCard(state: HomeUiState) {
    val c = Tide.colors
    val summary = "Spending over the last seven days. Today ${Money.format(state.spentTodayPaise)} of ${Money.format(state.baseBudgetPaise)}."
    TideCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Last 7 days", style = TideText.section, color = c.ink)
            Text("Daily limit ${Money.format(state.baseBudgetPaise)}", style = TideText.meta, color = c.ink3)
        }
        var picked by remember { mutableStateOf<Int?>(null) }
        var barsIn by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { barsIn = true }
        val pickedBar = picked?.let { state.bars.getOrNull(it) }
        Text(
            if (pickedBar != null) "${pickedBar.full}: ${Money.format(pickedBar.spentPaise)} of ${Money.format(state.baseBudgetPaise)}"
            else "Tap a bar to see what you spent that day",
            style = TideText.meta, color = if (pickedBar != null) c.ink else c.ink3,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Row(
            Modifier.fillMaxWidth().height(84.dp).semantics { contentDescription = summary },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.bars.forEachIndexed { i, b ->
                val chosen = picked == i
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "${b.full}, ${Money.format(b.spentPaise)} spent"
                        }
                        .clickable { picked = if (chosen) null else i },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val grown by animateFloatAsState(
                        if (barsIn) b.fraction else 0f,
                        tween(TideMotion.Slow, delayMillis = i * 45, easing = TideMotion.Out), label = "bar",
                    )
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier.fillMaxWidth().fillMaxHeight(grown.coerceAtLeast(0.05f)).clip(RoundedCornerShape(8.dp))
                                .bg(if (chosen || (b.today && picked == null)) c.accent else c.accentSoft),
                        )
                    }
                    Text(b.label, style = TideText.meta, color = if (chosen || b.today) c.ink else c.ink3)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Periods.monthName(state.now), style = TideText.bodyText, color = c.ink2)
            Text("${Money.format(state.monthLeftPaise)} left · ${state.monthDaysLeft} days to go", style = TideText.bodyText, color = c.ink2)
        }
        TideTrack(state.monthProgress)
    }
}
