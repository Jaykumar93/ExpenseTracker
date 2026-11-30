package com.tide.data.repo

import android.content.Context
import androidx.room.withTransaction
import com.tide.data.db.CandidateEntity
import com.tide.data.db.HabitEntity
import com.tide.data.db.TideDatabase
import com.tide.data.db.toDomain
import com.tide.domain.learn.HabitMiner
import com.tide.domain.learn.MerchantNormalizer
import com.tide.domain.learn.Sample
import com.tide.domain.model.Habit
import com.tide.domain.model.RecurringCandidate
import com.tide.domain.repo.HabitRepository
import com.tide.domain.repo.MerchantRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: TideDatabase,
    private val miner: HabitMiner,
    private val normalizer: MerchantNormalizer,
    private val merchants: MerchantRepository,
) : HabitRepository {

    private val prefs get() = context.getSharedPreferences("tide_internal", Context.MODE_PRIVATE)

    override fun observeAll(): Flow<List<Habit>> =
        db.habits().observeVisible().map { rows -> rows.map { it.toDomain() } }

    override fun observeCandidates(): Flow<List<RecurringCandidate>> =
        db.candidates().observeOpen().map { rows -> rows.map { it.toDomain() } }

    override suspend fun setActive(id: Long, active: Boolean) = db.habits().setActive(id, active)

    override suspend fun forget(id: Long) = db.habits().forget(id)

    override suspend fun acceptCandidate(candidate: RecurringCandidate) {
        merchants.setRule(candidate.merchant, candidate.category)
        db.candidates().accept(candidateKey(candidate.merchant, candidate.dayOfMonth))
    }

    override suspend fun dismissCandidate(candidate: RecurringCandidate) =
        db.candidates().dismiss(candidateKey(candidate.merchant, candidate.dayOfMonth))

    override suspend fun refresh() {
        val resetAt = prefs.getLong(KEY_RESET_AT, 0L)
        val samples = db.txns().taggedSamples()
            .filter { it.occurredAt >= resetAt }
            .map { Sample(it.merchant, it.category, it.occurredAt, it.amountPaise) }

        val mined = miner.mineHabits(samples)
        val recurring = miner.findRecurring(samples)

        db.withTransaction {
            val existing = db.habits().getAll().associateBy { it.habitKey }
            val seen = HashSet<String>()
            for (h in mined) {
                val key = habitKey(h)
                seen += key
                val old = existing[key]
                val entity = HabitEntity(
                    id = old?.id ?: 0,
                    habitKey = key,
                    name = h.name,
                    weekdays = h.weekdays.sorted().joinToString(","),
                    startHour = h.startHour,
                    endHour = h.endHour,
                    minPaise = h.minPaise,
                    maxPaise = h.maxPaise,
                    category = h.category,
                    support = h.support,
                    confidence = h.confidence,
                    active = old?.active ?: true,
                    forgotten = old?.forgotten ?: false,
                    sampleHours = h.sampleHours.joinToString(","),
                )
                if (old == null) db.habits().insert(entity) else db.habits().update(entity)
            }
            // Habits that no longer hold are removed, unless the user forgot them (kept so they stay gone).
            existing.values.filter { it.habitKey !in seen && !it.forgotten }.forEach { db.habits().delete(it.id) }

            val oldCandidates = db.candidates().getAll().associateBy { it.candidateKey }
            for (c in recurring) {
                val key = candidateKey(c.merchant, c.dayOfMonth)
                val old = oldCandidates[key]
                db.candidates().upsert(
                    CandidateEntity(
                        candidateKey = key,
                        merchant = c.merchant,
                        amountPaise = c.amountPaise,
                        dayOfMonth = c.dayOfMonth,
                        category = c.category,
                        occurrences = c.occurrences,
                        dismissed = old?.dismissed ?: false,
                        accepted = old?.accepted ?: false,
                    ),
                )
            }
        }
    }

    override suspend fun clearAll() {
        prefs.edit().putLong(KEY_RESET_AT, System.currentTimeMillis()).apply()
        db.withTransaction {
            db.habits().deleteAll()
            db.candidates().deleteAll()
        }
    }

    private fun habitKey(h: Habit) =
        "${h.category}|${h.weekdays.sorted().joinToString("")}|${h.startHour}-${h.endHour}"

    private fun candidateKey(merchant: String, day: Int) = "${normalizer.normalize(merchant)}|$day"

    private companion object {
        const val KEY_RESET_AT = "habits_reset_at"
    }
}
