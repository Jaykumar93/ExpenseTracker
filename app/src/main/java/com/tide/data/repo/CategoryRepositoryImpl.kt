package com.tide.data.repo

import androidx.room.withTransaction
import com.tide.data.db.TideDatabase
import com.tide.data.db.toDomain
import com.tide.domain.model.CategoryInfo
import com.tide.domain.repo.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val db: TideDatabase,
) : CategoryRepository {

    override fun observeAll(): Flow<List<CategoryInfo>> =
        db.categories().observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun setLimit(name: String, limitPaise: Long, warnPercent: Int) {
        val current = db.categories().get(name) ?: return
        db.categories().upsert(current.copy(limitPaise = limitPaise.coerceAtLeast(0), warnPercent = warnPercent.coerceIn(1, 100)))
    }

    override suspend fun shiftLimit(from: String, to: String, amountPaise: Long) {
        if (from == to || amountPaise <= 0) return
        db.withTransaction {
            val a = db.categories().get(from) ?: return@withTransaction
            val b = db.categories().get(to) ?: return@withTransaction
            val moved = minOf(amountPaise, a.limitPaise)
            db.categories().upsert(a.copy(limitPaise = a.limitPaise - moved))
            db.categories().upsert(b.copy(limitPaise = b.limitPaise + moved))
        }
    }
}
