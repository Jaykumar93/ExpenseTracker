package com.tide.ui.txn

import com.tide.domain.model.SpreadChoice
import com.tide.domain.model.Spread
import com.tide.domain.model.Split
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.Categories
import com.tide.domain.model.Money
import com.tide.domain.model.PayMode
import com.tide.domain.model.TaggedBy
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import com.tide.domain.repo.MerchantRepository
import com.tide.domain.repo.TransactionRepository
import com.tide.ui.common.ChipFlow
import com.tide.ui.common.TideTextField
import com.tide.ui.common.tideScreen
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.HairlineDivider
import com.tide.ui.design.Segmented
import com.tide.ui.design.SwitchVisual
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTopBar
import com.tide.ui.design.formatDay
import com.tide.ui.design.formatTime
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class TxnDetailViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val merchants: MerchantRepository,
) : ViewModel() {
    private val _txn = MutableStateFlow<Txn?>(null)
    val txn: StateFlow<Txn?> = _txn.asStateFlow()

    private val _missing = MutableStateFlow(false)
    val missing: StateFlow<Boolean> = _missing.asStateFlow()

    fun load(id: Long) {
        viewModelScope.launch {
            val t = transactions.get(id)
            _txn.value = t
            _missing.value = t == null
        }
    }

    fun save(
        id: Long,
        merchant: String,
        category: String,
        note: String,
        excludeFromAllowance: Boolean,
        sharePaise: Long?,
        settled: Boolean,
        spreadStart: Long,
        spreadDays: Int,
        alwaysTag: Boolean,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val before = transactions.get(id)
            transactions.update(id, merchant, category, note, excludeFromAllowance)
            transactions.setSplit(id, sharePaise, settled)
            transactions.setSpread(id, spreadStart, spreadDays)
            if (before == null || before.status != TxnStatus.OK || before.category != category) {
                transactions.setCategory(id, category, TaggedBy.USER)
            }
            if (alwaysTag) merchants.setRule(merchant, category)
            onDone()
        }
    }

    fun delete(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            transactions.delete(id)
            onDone()
        }
    }
}

/** View, correct, or delete one payment, and teach the app a rule for its merchant. */
@Composable
fun TxnDetailScreen(txnId: Long, onBack: () -> Unit) {
    val vm: TxnDetailViewModel = hiltViewModel()
    val txn by vm.txn.collectAsStateWithLifecycle()
    val missing by vm.missing.collectAsStateWithLifecycle()
    LaunchedEffect(txnId) { vm.load(txnId) }

    val t = txn
    if (t == null) {
        Column(Modifier.tideScreen().padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            TideTopBar("Payment", onBack)
            if (missing) {
                Text("This payment is no longer here.", style = TideText.bodyText, color = Tide.colors.ink2)
            }
        }
    } else {
        TxnDetailContent(t, vm, onBack)
    }
}

@Composable
private fun TxnDetailContent(t: Txn, vm: TxnDetailViewModel, onBack: () -> Unit) {
    val c = Tide.colors
    var category by rememberSaveable(t.id) { mutableStateOf(t.displayCategory) }
    var merchant by rememberSaveable(t.id) { mutableStateOf(t.merchant) }
    var note by rememberSaveable(t.id) { mutableStateOf(t.note) }
    var always by rememberSaveable(t.id) { mutableStateOf(false) }
    var whenIndex by rememberSaveable(t.id) { mutableIntStateOf(0) }
    var exclude by rememberSaveable(t.id) { mutableStateOf(t.excludeFromAllowance) }
    var shareText by rememberSaveable(t.id) {
        mutableStateOf(t.sharePaise?.let { if (it % 100 == 0L) (it / 100).toString() else "%.2f".format(it / 100.0) } ?: "")
    }
    var settled by rememberSaveable(t.id) { mutableStateOf(t.owedSettled) }
    var spreadChoice by rememberSaveable(t.id) { mutableStateOf(SpreadChoice.of(t.occurredAt, t.spreadStartMillis, t.spreadDays)) }
    var showMessage by rememberSaveable(t.id) { mutableStateOf(false) }
    var deleteArmed by rememberSaveable(t.id) { mutableStateOf(false) }
    var categoryError by remember { mutableStateOf(false) }

    val taggedText = when {
        t.status != TxnStatus.OK -> "Not tagged yet"
        t.taggedBy == TaggedBy.HABIT -> "Tagged by a habit"
        t.taggedBy == TaggedBy.MERCHANT_RULE -> "Tagged by a merchant rule"
        t.taggedBy == TaggedBy.USER -> "Tagged by you"
        else -> "Tagged"
    }
    val accountText = buildString {
        append(
            when (t.payMode) {
                PayMode.UPI -> "UPI"
                PayMode.CARD -> "Card"
                PayMode.CASH -> "Cash"
                PayMode.OTHER -> "Other"
            },
        )
        if (!t.accountTail.isNullOrBlank()) append(" · ••${t.accountTail}")
    }

    Column(Modifier.tideScreen()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TideTopBar("Payment", onBack)

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Money.format(t.amountPaise), style = TideText.money56, color = c.ink)
                Text("${formatDay(t.occurredAt)}, ${formatTime(t.occurredAt)}", style = TideText.bodyText, color = c.ink3)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = TideText.meta, color = c.ink3)
                ChipFlow {
                    Categories.ALL.forEach { name ->
                        TideChip(
                            text = name,
                            selected = category == name,
                            onClick = { category = name; categoryError = false },
                            icon = com.tide.ui.design.TideIcons.forCategory(name),
                        )
                    }
                }
                if (categoryError) {
                    Text(
                        "Choose a category first", style = TideText.meta, color = c.warn,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
            }

            TideGroup {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TideTextField(value = merchant, onValueChange = { merchant = it }, label = "Merchant name")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Paid with", style = TideText.meta, color = c.ink3)
                        Text(accountText, style = TideText.bodyStrong, color = c.ink)
                    }
                    TideTextField(value = note, onValueChange = { note = it }, label = "Note", placeholder = "Team lunch")
                }
            }

            TideGroup {
                ToggleRow(
                    title = "Always tag ${merchant.ifBlank { "this merchant" }}${category?.let { " as $it" } ?: ""}",
                    subtitle = "Next time it will be saved for you",
                    checked = always,
                    onChange = { always = it },
                )
                if (always) {
                    HairlineDivider()
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("When the rule applies", style = TideText.meta, color = c.ink3)
                        Segmented(listOf("Any time", "Around ${formatTime(t.occurredAt)}"), whenIndex, { whenIndex = it })
                    }
                }
            }

            TideGroup {
                val parsedShare = shareText.trim().toDoubleOrNull()?.let { Math.round(it * 100) }
                val validShare = Split.validShare(t.amountPaise, parsedShare)
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Paid for a group?", style = TideText.bodyStrong, color = c.ink)
                    Text(
                        if (validShare == null) "Enter only your part and it will count toward your spending. The rest shows as owed to you."
                        else "Your share ${Money.format(validShare)}. ${Money.format(t.amountPaise - validShare)} owed to you.",
                        style = TideText.meta, color = if (validShare == null) c.ink3 else c.accent,
                    )
                    TideTextField(
                        value = shareText, onValueChange = { shareText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(9) },
                        label = "Your share (₹)", placeholder = "Whole amount",
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    )
                    ChipFlow {
                        listOf(2, 3, 4, 5).forEach { n ->
                            TideChip("Split by $n", selected = false, onClick = {
                                Split.equalShare(t.amountPaise, n)?.let { share ->
                                    shareText = if (share % 100 == 0L) (share / 100).toString() else "%.2f".format(share / 100.0)
                                }
                            })
                        }
                        if (shareText.isNotBlank()) TideChip("Not split", selected = false, onClick = { shareText = ""; settled = false })
                    }
                }
                if (validShare != null) {
                    HairlineDivider()
                    ToggleRow(
                        title = "Paid back to me",
                        subtitle = "Turn on when the others have given you their part.",
                        checked = settled,
                        onChange = { settled = it },
                    )
                }
            }

            TideGroup {
                val spreadInfo = spreadChoice.resolve(t.occurredAt)
                val spreadBase = Split.validShare(t.amountPaise, shareText.trim().toDoubleOrNull()?.let { Math.round(it * 100) }) ?: t.amountPaise
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Does it cover more than one day?", style = TideText.bodyStrong, color = c.ink)
                    Text(
                        if (spreadInfo == null) "A bill for the month or a big grocery run? Spread it so one day isn't hit."
                        else "About ${Money.format(Spread.perDay(spreadBase, spreadInfo.second))} a day for ${spreadInfo.second} days.",
                        style = TideText.meta, color = if (spreadInfo == null) c.ink3 else c.accent,
                    )
                    ChipFlow {
                        SpreadChoice.entries.forEach { option ->
                            TideChip(option.label, selected = option == spreadChoice, onClick = { spreadChoice = option })
                        }
                    }
                }
            }

            TideGroup {
                ToggleRow(
                    title = "Leave out of today's allowance",
                    subtitle = "For one-off or shared payments.",
                    checked = exclude,
                    onChange = { exclude = it },
                )
            }

            TideGroup {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .semantics { role = Role.Button; stateDescription = if (showMessage) "Expanded" else "Collapsed" }
                        .clickable { showMessage = !showMessage }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TideIcon("msg", tint = c.ink2)
                    Column(Modifier.weight(1f)) {
                        Text("Original message", style = TideText.bodyStrong, color = c.ink)
                        Text(taggedText, style = TideText.meta, color = c.ink3)
                    }
                    TideIcon(if (showMessage) "x" else "chev", tint = c.ink2, size = 18.dp)
                }
                if (showMessage) {
                    Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                        Text(
                            t.originalText
                                ?: "The message text isn't kept. Turn on Keep original message text in Settings to see it here.",
                            style = TideText.meta, color = c.ink2,
                            modifier = Modifier.fillMaxWidth().background(c.paper2, com.tide.ui.design.TileShape).padding(12.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.padding(4.dp))
        }

        // Sticky actions stay in reach while the form scrolls.
        HairlineDivider()
        Column(
            Modifier.fillMaxWidth().background(c.paper).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CtaButton(
                "Save changes", height = 56.dp, modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val cat = category
                    if (cat == null) {
                        categoryError = true
                    } else {
                        vm.save(
                            t.id, merchant.trim().ifBlank { t.merchant }, cat, note.trim(), exclude,
                            Split.validShare(t.amountPaise, shareText.trim().toDoubleOrNull()?.let { Math.round(it * 100) }),
                            settled, spreadChoice.resolve(t.occurredAt)?.first ?: 0L, spreadChoice.resolve(t.occurredAt)?.second ?: 1,
                            always, onBack,
                        )
                    }
                },
            )
            GhostButton(
                text = if (deleteArmed) "Tap again to delete" else "Delete payment",
                icon = "trash", warn = deleteArmed, modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (!deleteArmed) deleteArmed = true else vm.delete(t.id, onBack)
                },
            )
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Tide.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
            }
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = TideText.bodyStrong, color = c.ink)
            Text(subtitle, style = TideText.meta, color = c.ink3)
        }
        SwitchVisual(checked)
    }
}

