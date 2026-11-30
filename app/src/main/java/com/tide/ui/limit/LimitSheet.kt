package com.tide.ui.limit

import com.tide.domain.model.countedIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.CategoryInfo
import com.tide.domain.model.Categories
import com.tide.domain.model.Direction
import com.tide.domain.model.Money
import com.tide.domain.model.TxnStatus
import com.tide.domain.repo.CategoryRepository
import com.tide.domain.repo.TransactionRepository
import com.tide.ui.common.ChipFlow
import com.tide.ui.common.TideTextField
import com.tide.ui.common.digitsOnly
import com.tide.ui.common.parseRupees
import com.tide.ui.design.CategoryIcon
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideSheet
import com.tide.ui.design.TideText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LimitViewModel @Inject constructor(
    private val categories: CategoryRepository,
    transactions: TransactionRepository,
) : ViewModel() {
    val infos: StateFlow<List<CategoryInfo>> =
        categories.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Spent per category since the start of this month (debits that are tagged). */
    val spentThisMonth: StateFlow<Map<String, Long>> =
        transactions.observeAll().map { list ->
            val start = monthStart()
            val zone = java.time.ZoneId.systemDefault()
            val end = java.time.Instant.ofEpochMilli(start).atZone(zone).toLocalDate().plusMonths(1)
                .atStartOfDay(zone).toInstant().toEpochMilli()
            list.filter { it.direction == Direction.DEBIT && it.status == TxnStatus.OK }
                .groupBy { it.category ?: "" }
                .mapValues { e -> e.value.sumOf { it.countedIn(start, end) } }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun save(category: String, limitPaise: Long, warnPercent: Int, onDone: () -> Unit) {
        viewModelScope.launch {
            categories.setLimit(category, limitPaise, warnPercent)
            onDone()
        }
    }

    private fun monthStart(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}

/** Set or change a monthly limit for one category, with the level at which to warn. */
@Composable
fun LimitSheet(category: String, adding: Boolean, onDismiss: () -> Unit) {
    val vm: LimitViewModel = hiltViewModel()
    val c = Tide.colors
    val infos by vm.infos.collectAsStateWithLifecycle()
    val spent by vm.spentThisMonth.collectAsStateWithLifecycle()

    var selected by remember { mutableStateOf(category) }
    var amountText by remember { mutableStateOf("") }
    var warn by remember { mutableIntStateOf(80) }
    var loadedFor by remember { mutableStateOf<String?>(null) }
    var showError by remember { mutableStateOf(false) }
    val amountFocus = remember { FocusRequester() }

    // Load the stored limit for the selected category once it is available.
    LaunchedEffect(infos, selected) {
        if (loadedFor != selected) {
            val info = infos.firstOrNull { it.name == selected }
            if (info != null) {
                amountText = (info.limitPaise / 100).toString()
                warn = info.warnPercent
                loadedFor = selected
            }
        }
    }

    fun step(delta: Long) {
        showError = false
        amountText = (parseRupees(amountText) + delta).coerceIn(0L, 99_999_999L).toString()
    }

    TideSheet(onDismiss) {
        Text(if (adding) "Add a limit" else "$selected limit", style = TideText.section, color = c.ink)

        if (adding) {
            ChipFlow {
                Categories.ALL.forEach { name ->
                    TideChip(name, selected = name == selected, onClick = { selected = name; showError = false })
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                CategoryIcon(selected)
                Column {
                    Text("Spent so far this month", style = TideText.meta, color = c.ink3)
                    Text(Money.format(spent[selected] ?: 0L), style = TideText.title16, color = c.ink)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            StepButton("−", "Lower by 500 rupees") { step(-500) }
            TideTextField(
                value = amountText,
                onValueChange = { amountText = digitsOnly(it, 8); showError = false },
                label = "Monthly limit in rupees",
                keyboardType = KeyboardType.Number,
                error = if (showError) "Enter a limit above zero" else null,
                focusRequester = amountFocus,
                modifier = Modifier.weight(1f),
            )
            StepButton("+", "Raise by 500 rupees") { step(500) }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Warn me at", style = TideText.meta, color = c.ink3)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(70, 80, 90).forEach { p ->
                    TideChip("$p%", selected = warn == p, onClick = { warn = p })
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GhostButton("Cancel", onClick = onDismiss, modifier = Modifier.weight(1f), height = 56.dp)
            CtaButton(
                "Save limit", height = 56.dp, modifier = Modifier.weight(1f),
                onClick = {
                    val rupees = parseRupees(amountText)
                    if (rupees <= 0L) {
                        showError = true
                        amountFocus.requestFocus()
                    } else {
                        vm.save(selected, Money.paise(rupees), warn, onDismiss)
                    }
                },
            )
        }
    }
}

@Composable
private fun StepButton(symbol: String, label: String, onClick: () -> Unit) {
    val c = Tide.colors
    Box(
        Modifier.size(56.dp).clip(CircleShape).background(c.card).border(1.dp, c.line, CircleShape)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = TideText.section, color = c.ink)
    }
}
