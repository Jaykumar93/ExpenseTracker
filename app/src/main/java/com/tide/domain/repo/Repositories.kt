package com.tide.domain.repo

import com.tide.domain.model.CategoryInfo
import com.tide.domain.model.Habit
import com.tide.domain.model.MerchantRule
import com.tide.domain.model.NewExpense
import com.tide.domain.model.RecurringCandidate
import com.tide.domain.model.Settings
import com.tide.domain.model.TaggedBy
import com.tide.domain.model.Txn
import com.tide.domain.model.UnreadableMessage
import kotlinx.coroutines.flow.Flow

/** Contracts between the UI/capture code and the data layer. Implemented in com.tide.data.repo. */

interface TransactionRepository {
    /** Newest first. */
    fun observeAll(): Flow<List<Txn>>
    fun observe(id: Long): Flow<Txn?>
    /** Transactions whose status is GUESS or NONE, newest first. */
    fun observeNeedsTagging(): Flow<List<Txn>>
    suspend fun get(id: Long): Txn?

    suspend fun addManual(expense: NewExpense): Long
    /** Accept the current guess: status OK, category = guess, taggedBy HABIT. */
    suspend fun confirmGuess(id: Long)
    suspend fun setCategory(id: Long, category: String, taggedBy: TaggedBy = TaggedBy.USER)
    suspend fun update(id: Long, merchant: String, category: String?, note: String, excludeFromAllowance: Boolean)
    suspend fun delete(id: Long)
    /** Split a payment: [sharePaise] is your part (null clears the split); [settled] means friends paid you back. */
    suspend fun setSplit(id: Long, sharePaise: Long?, settled: Boolean)
    /** Spread a payment over [days] days starting at [startMillis]. 1 day or fewer clears the spread. */
    suspend fun setSpread(id: Long, startMillis: Long, days: Int)
    /** Undo an auto-saved capture: puts it back to needing a tag (status GUESS or NONE). */
    suspend fun undoAutoSave(id: Long)

    fun observeUnreadable(): Flow<List<UnreadableMessage>>
    suspend fun dismissUnreadable(id: Long)
}

interface CategoryRepository {
    fun observeAll(): Flow<List<CategoryInfo>>
    suspend fun setLimit(name: String, limitPaise: Long, warnPercent: Int)
    /** Move limit money from one category to another, never below zero. */
    suspend fun shiftLimit(from: String, to: String, amountPaise: Long)
}

interface MerchantRepository {
    fun observeAll(): Flow<List<MerchantRule>>
    /** Always tag this merchant as this category from now on. */
    suspend fun setRule(merchant: String, category: String)
    /** Merge one merchant name into another (aliases and history move across). */
    suspend fun merge(from: String, into: String)
}

interface HabitRepository {
    fun observeAll(): Flow<List<Habit>>
    fun observeCandidates(): Flow<List<RecurringCandidate>>
    suspend fun setActive(id: Long, active: Boolean)
    suspend fun forget(id: Long)
    /** Accept a recurring candidate: creates a merchant rule so future payments are tagged. */
    suspend fun acceptCandidate(candidate: RecurringCandidate)
    suspend fun dismissCandidate(candidate: RecurringCandidate)
    /** Recompute habits and recurring candidates from tagged history. */
    suspend fun refresh()
    suspend fun clearAll()
}

interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun update(transform: (Settings) -> Settings)
}
