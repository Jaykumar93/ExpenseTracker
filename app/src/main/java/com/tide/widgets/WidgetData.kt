package com.tide.widgets

import com.tide.domain.model.countedIn
import android.content.Context
import com.tide.domain.model.Direction
import com.tide.domain.money.BudgetCalculator
import com.tide.domain.money.CategoryState
import com.tide.domain.money.PaceCalculator
import com.tide.domain.money.PaceStatus
import com.tide.domain.repo.CategoryRepository
import com.tide.domain.repo.SettingsRepository
import com.tide.domain.repo.TransactionRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** Lets widgets (which are not Hilt-injected) reach the repositories. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun transactions(): TransactionRepository
    fun categories(): CategoryRepository
    fun settings(): SettingsRepository
}

data class CategoryBar(
    val name: String,
    val spentPaise: Long,
    val limitPaise: Long,
    val over: Boolean,
) {
    /** 0f..1f for the bar. */
    val progress: Float
        get() = if (limitPaise <= 0) 0f else (spentPaise.toFloat() / limitPaise.toFloat()).coerceIn(0f, 1f)
}

/** Everything the three widgets need, computed once per update. */
data class WidgetSnapshot(
    val available: Boolean,
    val leftPaise: Long,
    /** 0f..1f, how full the water is. */
    val level: Float,
    val paceText: String,
    val over: Boolean,
    val categories: List<CategoryBar>,
    val monthLabel: String,
) {
    companion object {
        val EMPTY = WidgetSnapshot(
            available = false, leftPaise = 0, level = 0f, paceText = "Open Tide", over = false,
            categories = emptyList(), monthLabel = "",
        )
    }
}

internal object WidgetData {
    /** Never throws. If anything goes wrong the widget shows a calm placeholder. */
    suspend fun load(context: Context): WidgetSnapshot = try {
        loadInternal(context)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        WidgetSnapshot.EMPTY
    }

    private suspend fun loadInternal(context: Context): WidgetSnapshot {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val zone = ZoneId.systemDefault()
        val settings = ep.settings().settings.first()
        val txns = ep.transactions().observeAll().first()
        val categories = ep.categories().observeAll().first()

        val now = System.currentTimeMillis()
        val today = LocalDate.now(zone)
        val dayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEnd = today.withDayOfMonth(1).plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val spentToday = txns
            .filter { it.direction == Direction.DEBIT && !it.excludeFromAllowance }
            .sumOf { it.countedIn(dayStart, dayEnd) }

        val day = PaceCalculator.day(
            spentTodayPaise = spentToday,
            dayBudgetPaise = settings.dayBudgetPaise,
            nowMillis = now,
            wakeStartHour = settings.wakeStartHour,
            wakeEndHour = settings.wakeEndHour,
            zone = zone,
        )

        val bars = categories
            .filter { it.limitPaise > 0 }
            .map { c ->
                val spent = txns
                    .filter { it.direction == Direction.DEBIT && it.category == c.name }
                    .sumOf { it.countedIn(monthStart, monthEnd) }
                val state = BudgetCalculator.category(spent, c.limitPaise, c.warnPercent)
                CategoryBar(c.name, spent, c.limitPaise, over = state == CategoryState.OVER)
            }
            .sortedByDescending { it.spentPaise.toFloat() / it.limitPaise.toFloat() }
            .take(3)

        return WidgetSnapshot(
            available = true,
            leftPaise = day.leftPaise,
            level = day.level,
            paceText = day.paceText,
            over = day.status == PaceStatus.OVER,
            categories = bars,
            monthLabel = today.month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
        )
    }
}
