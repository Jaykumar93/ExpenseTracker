package com.tide.ui.add

import com.tide.ui.design.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.Categories
import com.tide.domain.model.Money
import com.tide.domain.model.NewExpense
import com.tide.domain.model.PayMode
import com.tide.domain.model.Split
import com.tide.domain.model.SpreadChoice
import com.tide.domain.repo.TransactionRepository
import com.tide.ui.capture.SplitRow
import com.tide.ui.capture.SpreadRow
import com.tide.ui.common.TideTextField
import com.tide.ui.design.CtaButton
import com.tide.ui.design.Segmented
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideSheet
import com.tide.ui.design.TideText
import com.tide.ui.design.TileShape
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class AddExpenseViewModel @Inject constructor(
    private val transactions: TransactionRepository,
) : ViewModel() {
    fun save(expense: NewExpense, people: Int, spread: SpreadChoice, onDone: () -> Unit) {
        viewModelScope.launch {
            val id = transactions.addManual(expense)
            Split.equalShare(expense.amountPaise, people)?.let { share -> transactions.setSplit(id, share, false) }
            spread.resolve(expense.occurredAt)?.let { (start, days) -> transactions.setSpread(id, start, days) }
            onDone()
        }
    }
}

private val PAY_LABELS = listOf("Cash", "UPI", "Card")
private val PAY_MODES = listOf(PayMode.CASH, PayMode.UPI, PayMode.CARD)
private val PAD_KEYS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0", "del")

/**
 * Manual entry. The amount uses an on-screen number pad, so the system keyboard only appears for the note.
 * Works with no SMS access at all.
 */
@Composable
fun AddExpenseSheet(initialCategory: String? = null, onDismiss: () -> Unit) {
    val vm: AddExpenseViewModel = hiltViewModel()
    val c = Tide.colors
    var digits by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(initialCategory ?: "Food") }
    var payIndex by rememberSaveable { mutableIntStateOf(0) }
    var note by rememberSaveable { mutableStateOf("") }
    var people by rememberSaveable { mutableIntStateOf(1) }
    var spread by rememberSaveable { mutableStateOf(SpreadChoice.NONE) }
    var showError by remember { mutableStateOf(false) }
    val amountFocus = remember { FocusRequester() }

    val rupees = digits.toLongOrNull() ?: 0L

    fun press(key: String) {
        showError = false
        digits = when (key) {
            "del" -> digits.dropLast(1)
            else -> (digits + key).trimStart('0').take(7)
        }
    }

    fun addAmount(n: Long) {
        showError = false
        digits = ((rupees + n).coerceAtMost(9_999_999L)).toString()
    }

    TideSheet(onDismiss) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Add expense", style = TideText.section, color = c.ink)
            Box(
                Modifier.heightIn(min = 48.dp).clip(TileShape)
                    .semantics { contentDescription = "Close"; role = Role.Button }
                    .clickable(onClick = onDismiss).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { TideIcon("x", tint = c.ink) }
        }

        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                Money.format(Money.paise(rupees)),
                style = TideText.money56,
                color = if (rupees == 0L) c.ink3 else c.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
                    .focusRequester(amountFocus).focusable()
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = "Amount ${Money.format(Money.paise(rupees))}"
                    },
            )
            Text(
                if (showError) "Enter an amount first" else "",
                style = TideText.meta, color = c.warn, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().heightIn(min = 16.dp)
                    .semantics { liveRegion = LiveRegionMode.Assertive },
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                listOf(50L, 100L, 500L).forEach { n ->
                    TideChip(text = "+₹$n", selected = false, onClick = { addAmount(n) })
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PAD_KEYS.chunked(3).forEach { rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowKeys.forEach { k -> PadKey(k, Modifier.weight(1f)) { press(k) } }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = TideText.meta, color = c.ink3)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Categories.ALL.forEach { name ->
                        TideChip(text = name, selected = name == category, onClick = { category = name })
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Paid with", style = TideText.meta, color = c.ink3)
                Segmented(PAY_LABELS, payIndex, { payIndex = it })
            }

            SplitRow(amountPaise = Money.paise(rupees), people = people, onPeople = { people = it })
            SpreadRow(
                totalPaise = Split.equalShare(Money.paise(rupees), people) ?: Money.paise(rupees),
                choice = spread, onChoice = { spread = it },
            )

            TideTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note",
                placeholder = "Optional, for example Team lunch",
            )
        }

        CtaButton(
            text = "Save expense",
            height = 56.dp,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (rupees <= 0L) {
                    showError = true
                    amountFocus.requestFocus()
                } else {
                    val cleanNote = note.trim()
                    vm.save(
                        NewExpense(
                            amountPaise = Money.paise(rupees),
                            category = category,
                            merchant = cleanNote.ifBlank { PAY_LABELS[payIndex] + " expense" },
                            note = cleanNote,
                            payMode = PAY_MODES[payIndex],
                            occurredAt = System.currentTimeMillis(),
                        ),
                        people, spread,
                        onDismiss,
                    )
                }
            },
        )
    }
}

@Composable
private fun PadKey(key: String, modifier: Modifier, onPress: () -> Unit) {
    val c = Tide.colors
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier.pressScale(source, 0.94f).heightIn(min = 52.dp).clip(TileShape).background(c.paper)
            .semantics { role = Role.Button; contentDescription = if (key == "del") "Delete" else key }
            .clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current, onClick = onPress),
        contentAlignment = Alignment.Center,
    ) {
        if (key == "del") TideIcon("back", tint = c.ink)
        else Text(key, style = TideText.title16.copy(fontSize = 20.sp), color = c.ink)
    }
}
