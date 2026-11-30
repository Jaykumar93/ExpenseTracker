package com.tide.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TxnDao {
    @Query("SELECT * FROM txns ORDER BY occurredAt DESC")
    fun observeAll(): Flow<List<TxnEntity>>

    @Query("SELECT * FROM txns WHERE id = :id")
    fun observe(id: Long): Flow<TxnEntity?>

    @Query("SELECT * FROM txns WHERE status != 'OK' ORDER BY occurredAt DESC")
    fun observeNeedsTagging(): Flow<List<TxnEntity>>

    @Query("SELECT * FROM txns WHERE id = :id")
    suspend fun get(id: Long): TxnEntity?

    /** Returns -1 when the unique reference number already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: TxnEntity): Long

    @Update
    suspend fun update(entity: TxnEntity)

    @Query("DELETE FROM txns WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM txns WHERE occurredAt BETWEEN :from AND :to")
    suspend fun between(from: Long, to: Long): List<TxnEntity>

    @Query("SELECT * FROM txns WHERE refNo = :ref LIMIT 1")
    suspend fun findByRef(ref: String): TxnEntity?

    @Query("SELECT merchant, category, occurredAt, amountPaise FROM txns WHERE status = 'OK' AND category IS NOT NULL AND direction = 'DEBIT'")
    suspend fun taggedSamples(): List<SampleRow>

    @Query(
        "SELECT COALESCE(SUM(COALESCE(sharePaise, amountPaise)), 0) FROM txns WHERE status = 'OK' AND direction = 'DEBIT' " +
            "AND category = :category AND occurredAt >= :from AND occurredAt < :to",
    )
    suspend fun categorySpent(category: String, from: Long, to: Long): Long

    @Query("UPDATE txns SET category = :category, status = 'OK', taggedBy = 'MERCHANT_RULE', confidence = 100 WHERE merchant = :merchant AND status != 'OK' AND direction = 'DEBIT'")
    suspend fun applyRule(merchant: String, category: String)

    @Query("UPDATE txns SET merchant = :into, normMerchant = :norm WHERE merchant = :from")
    suspend fun renameMerchant(from: String, into: String, norm: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE name = :name")
    suspend fun get(name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CategoryEntity)
}

@Dao
interface MerchantDao {
    @Query("SELECT * FROM merchants ORDER BY name")
    fun observeMerchants(): Flow<List<MerchantEntity>>

    @Query("SELECT * FROM merchant_aliases")
    fun observeAliases(): Flow<List<AliasEntity>>

    @Query("SELECT * FROM merchants")
    suspend fun getMerchants(): List<MerchantEntity>

    @Query("SELECT * FROM merchant_aliases")
    suspend fun getAliases(): List<AliasEntity>

    @Query("SELECT * FROM merchants WHERE name = :name")
    suspend fun getMerchant(name: String): MerchantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMerchant(entity: MerchantEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlias(entity: AliasEntity)

    @Query("UPDATE merchant_aliases SET merchantName = :into WHERE merchantName = :from")
    suspend fun moveAliases(from: String, into: String)

    @Query("DELETE FROM merchants WHERE name = :name")
    suspend fun deleteMerchant(name: String)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE forgotten = 0 ORDER BY confidence DESC")
    fun observeVisible(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getAll(): List<HabitEntity>

    @Insert
    suspend fun insert(entity: HabitEntity): Long

    @Update
    suspend fun update(entity: HabitEntity)

    @Query("UPDATE habits SET active = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("UPDATE habits SET forgotten = 1 WHERE id = :id")
    suspend fun forget(id: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM habits")
    suspend fun deleteAll()
}

@Dao
interface CandidateDao {
    @Query("SELECT * FROM habit_candidates WHERE dismissed = 0 AND accepted = 0 ORDER BY occurrences DESC")
    fun observeOpen(): Flow<List<CandidateEntity>>

    @Query("SELECT * FROM habit_candidates")
    suspend fun getAll(): List<CandidateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CandidateEntity)

    @Query("UPDATE habit_candidates SET dismissed = 1 WHERE candidateKey = :key")
    suspend fun dismiss(key: String)

    @Query("UPDATE habit_candidates SET accepted = 1 WHERE candidateKey = :key")
    suspend fun accept(key: String)

    @Query("DELETE FROM habit_candidates")
    suspend fun deleteAll()
}

@Dao
interface UnreadableDao {
    @Query("SELECT * FROM unreadable ORDER BY receivedAt DESC")
    fun observeAll(): Flow<List<UnreadableEntity>>

    @Insert
    suspend fun insert(entity: UnreadableEntity): Long

    @Query("DELETE FROM unreadable WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SeenKeyDao {
    @Query("SELECT COUNT(*) FROM seen_keys WHERE hash = :hash AND at BETWEEN :from AND :to")
    suspend fun countNear(hash: String, from: Long, to: Long): Int

    @Insert
    suspend fun insert(entity: SeenKeyEntity): Long

    @Query("DELETE FROM seen_keys WHERE at < :before")
    suspend fun deleteOlderThan(before: Long)
}
