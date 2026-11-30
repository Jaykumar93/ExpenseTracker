package com.tide.ui.budgets

import com.tide.domain.model.countedIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.CategoryInfo
import com.tide.domain.model.Direction
import com.tide.domain.model.Settings
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import com.tide.domain.money.BudgetCalculator
import com.tide.domain.money.CategoryState
import com.tide.domain.money.MonthStats
import com.tide.domain.repo.CategoryRepository
import com.tide.domain.repo.SettingsRepository
import com.tide.domain.repo.TransactionRepository
import com.tide.ui.home.Periods
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryRow(
    val name: String,
    val spentPaise: Long,
    val limitPaise: Long,
    val warnPercent: Int,
    val state: CategoryState,
    val progress: Float,
)

data class HeadsUp(val over: CategoryRow, val spare: CategoryRow, val overByPaise: Long, val spareByPaise: Long)

data class BudgetsUiState(
    val loading: Boolean = true,
    val month: MonthStats? = null,
    val monthLabel: String = "",
    val monthBudgetPaise: Long = 0,
    val rows: List<CategoryRow> = emptyList(),
    val headsUp: HeadsUp? = null,
    val rollover: Boolean = true,
)

/** Amount moved between categories by the heads-up action, in paise (₹500). */
const val SHIFT_AMOUNT_PAISE = 50_000L
/** A category must have at least this much room (₹600) to be offered as the source. */
private const val SPARE_THRESHOLD_PAISE = 60_000L

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val headsUpDismissed = MutableStateFlow(false)

    val state: StateFlow<BudgetsUiState> = combine(
        transactions.observeAll(),
        categories.observeAll(),
        settingsRepository.settings,
        headsUpDismissed,
    ) { txns, cats, settings, dismissed -> build(txns, cats, settings, dismissed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    private fun build(txns: List<Txn>, cats: List<CategoryInfo>, s: Settings, dismissed: Boolean): BudgetsUiState {
        val now = System.currentTimeMillis()
        val monthStart = Periods.startOfMonth(now)
        val monthEnd = Periods.startOf(Periods.toDate(now).withDayOfMonth(1).plusMonths(1))
        val monthDebits = txns.filter { it.direction == Direction.DEBIT }
        val month = BudgetCalculator.month(monthDebits.sumOf { it.countedIn(monthStart, monthEnd) }, s.monthBudgetPaise, now)

        val rows = cats.map { info ->
            val spent = monthDebits
                .filter { it.status == TxnStatus.OK && it.category == info.name }
                .sumOf { it.countedIn(monthStart, monthEnd) }
            CategoryRow(
                name = info.name,
                spentPaise = spent,
                limitPaise = info.limitPaise,
                warnPercent = info.warnPercent,
                state = BudgetCalculator.category(spent, info.limitPaise, info.warnPercent),
                progress = if (info.limitPaise <= 0) 0f else (spent.toFloat() / info.limitPaise).coerceIn(0f, 1f),
            )
        }.sortedByDescending { if (it.limitPaise <= 0) 0f else it.spentPaise.toFloat() / it.limitPaise }

        val over = rows.firstOrNull { it.state == CategoryState.OVER }
        val spare = if (over == null) null else rows
            .filter { it.name != over.name && it.limitPaise - it.spentPaise >= SPARE_THRESHOLD_PAISE }
            .maxByOrNull { it.limitPaise - it.spentPaise }
        val headsUp = if (over != null && spare != null && !dismissed) {
            HeadsUp(over, spare, over.spentPaise - over.limitPaise, spare.limitPaise - spare.spentPaise)
        } else null

        return BudgetsUiState(
            loading = false,
            month = month,
            monthLabel = Periods.monthName(now),
            monthBudgetPaise = s.monthBudgetPaise,
            rows = rows,
            headsUp = headsUp,
            rollover = s.rolloverEnabled,
        )
    }

    fun shift(from: String, to: String) {
        viewModelScope.launch { categories.shiftLimit(from, to, SHIFT_AMOUNT_PAISE) }
    }

    fun keepAsIs() {
        headsUpDismissed.value = true
    }

    fun setRollover(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.update { it.copy(rolloverEnabled = enabled) } }
    }
}
