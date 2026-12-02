package com.tide.ui.home

import com.tide.domain.model.countedIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.capture.CaptureActions
import com.tide.domain.model.Direction
import com.tide.domain.model.Habit
import com.tide.domain.model.Money
import com.tide.domain.model.Settings
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import com.tide.domain.model.UnreadableMessage
import com.tide.domain.money.BudgetCalculator
import com.tide.domain.money.CarryForward
import com.tide.domain.money.DayStats
import com.tide.domain.money.PaceCalculator
import com.tide.domain.repo.HabitRepository
import com.tide.domain.repo.SettingsRepository
import com.tide.domain.repo.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DayBar(val label: String, val fraction: Float, val today: Boolean, val spentPaise: Long, val full: String = "")

data class HomeUiState(
    val loading: Boolean = true,
    val empty: Boolean = false,
    val now: Long = System.currentTimeMillis(),
    val day: DayStats? = null,
    /** Today's allowance. With carry-forward on, it already includes what earlier days left or took. */
    val dayBudgetPaise: Long = 0,
    /** The plain daily allowance from Settings, before any carry-over. The week chart is drawn against it. */
    val baseBudgetPaise: Long = 0,
    val carryOn: Boolean = false,
    /** Left over (positive) or overspent (negative) on earlier days this month. */
    val carryPaise: Long = 0,
    val spentTodayPaise: Long = 0,
    val bars: List<DayBar> = emptyList(),
    val monthLeftPaise: Long = 0,
    val monthProgress: Float = 0f,
    val monthDaysLeft: Int = 0,
    val tagCount: Int = 0,
    val tagCards: List<Txn> = emptyList(),
    val todayTxns: List<Txn> = emptyList(),
    val unreadable: List<UnreadableMessage> = emptyList(),
    val habitLine: String? = null,
    /** Total still owed to you from payments you split. */
    val owedPaise: Long = 0,
    /** First name for the greeting. Empty when not signed in. */
    val userName: String = "",
)

private data class RawData(
    val txns: List<Txn>,
    val settings: Settings,
    val habits: List<Habit>,
    val unreadable: List<UnreadableMessage>,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    settingsRepository: SettingsRepository,
    habitRepository: HabitRepository,
    private val captureActions: CaptureActions,
) : ViewModel() {

    private val minimumElapsed = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000)
        }
    }

    init {
        // Keep the skeleton on screen long enough to read as a calm loading state, not a flash.
        viewModelScope.launch {
            delay(450)
            minimumElapsed.value = true
        }
    }

    private val raw = combine(
        transactions.observeAll(),
        settingsRepository.settings,
        habitRepository.observeAll(),
        transactions.observeUnreadable(),
    ) { t, s, h, u -> RawData(t, s, h, u) }

    val state: StateFlow<HomeUiState> = combine(raw, ticker, minimumElapsed) { data, now, ready ->
        build(data, now, ready)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun build(data: RawData, now: Long, ready: Boolean): HomeUiState {
        val s = data.settings
        val dayStart = Periods.startOfDay(now)
        val today = Periods.toDate(now)
        val countsAgainstDay: (Txn) -> Boolean = { it.direction == Direction.DEBIT && !it.excludeFromAllowance }

        fun spentOn(date: LocalDate): Long {
            val from = Periods.startOf(date)
            val to = Periods.startOf(date.plusDays(1))
            return data.txns.filter { countsAgainstDay(it) }.sumOf { it.countedIn(from, to) }
        }

        val spentToday = spentOn(today)
        // Carry-forward: finished days this month (from the day it was switched on) move their leftover to today.
        val carryFrom = maxOf(Periods.toDate(Periods.startOfMonth(now)), Periods.toDate(s.carryStartMillis))
        val closedDays = generateSequence(carryFrom) { it.plusDays(1) }.takeWhile { it.isBefore(today) }.toList()
        val carry = if (s.carryForwardEnabled && s.carryStartMillis > 0) {
            CarryForward.carry(s.dayBudgetPaise, closedDays.map { spentOn(it) })
        } else 0L
        val allowance = CarryForward.todayAllowance(s.dayBudgetPaise, carry).coerceAtLeast(0L)
        val day = PaceCalculator.day(spentToday, allowance, now, s.wakeStartHour, s.wakeEndHour)

        val budget = s.dayBudgetPaise.coerceAtLeast(1)
        val bars = (6 downTo 1).map { i ->
            val d = today.minusDays(i.toLong())
            val spent = spentOn(d)
            DayBar(Periods.narrowDay(d), (spent.toFloat() / budget).coerceIn(0f, 1f), false, spent, fullDay(d))
        } + DayBar("Today", (spentToday.toFloat() / budget).coerceIn(0f, 1f), true, spentToday, "Today")

        val monthStart = Periods.startOfMonth(now)
        val monthEnd = Periods.startOf(Periods.toDate(now).withDayOfMonth(1).plusMonths(1))
        val monthSpent = data.txns.filter { it.direction == Direction.DEBIT }.sumOf { it.countedIn(monthStart, monthEnd) }
        val month = BudgetCalculator.month(monthSpent, s.monthBudgetPaise, now)

        val needTag = data.txns.filter { it.status != TxnStatus.OK }
        val todayList = data.txns.filter { it.occurredAt >= dayStart }

        return HomeUiState(
            loading = !ready,
            empty = data.txns.isEmpty(),
            now = now,
            day = day,
            dayBudgetPaise = allowance,
            baseBudgetPaise = s.dayBudgetPaise,
            carryOn = s.carryForwardEnabled && s.carryStartMillis > 0,
            carryPaise = carry,
            spentTodayPaise = spentToday,
            bars = bars,
            monthLeftPaise = month.leftPaise,
            monthProgress = month.progress,
            monthDaysLeft = month.daysLeft,
            tagCount = needTag.size,
            tagCards = needTag.take(2),
            todayTxns = todayList,
            unreadable = data.unreadable.take(2),
            habitLine = habitLine(data.habits),
            owedPaise = data.txns.sumOf { it.owedPaise },
            userName = if (s.sessionActive) com.tide.domain.model.ProfileRules.firstName(s.accountName) else "",
        )
    }

    private fun fullDay(d: LocalDate): String =
        "${d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())} ${d.dayOfMonth} ${d.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())}"

    private fun habitLine(habits: List<Habit>): String? {
        val h = habits.filter { it.active }.maxByOrNull { it.confidence } ?: return null
        val mid = (h.minPaise + h.maxPaise) / 2
        val rounded = ((mid / 100 + 5) / 10) * 10 * 100
        val hour = (h.startHour + h.endHour) / 2
        return "Learned: ${h.name.lowercase()}, about ${Money.format(rounded)} around ${Periods.hourLabel(hour)}"
    }

    fun confirm(id: Long) {
        viewModelScope.launch { transactions.confirmGuess(id) }
    }

    fun setCategory(id: Long, category: String) {
        viewModelScope.launch { transactions.setCategory(id, category) }
    }

    fun dismissUnreadable(id: Long) {
        viewModelScope.launch { transactions.dismissUnreadable(id) }
    }

    fun rescan() {
        viewModelScope.launch {
            val found = captureActions.rescan()
            _messages.tryEmit(
                if (found > 0) "Scanned your inbox. Found $found missing ${if (found == 1) "payment" else "payments"}."
                else "Scanned your inbox. Nothing new found.",
            )
        }
    }
}
