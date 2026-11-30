package com.tide.data.repo

import androidx.room.withTransaction
import com.tide.data.db.AliasEntity
import com.tide.data.db.MerchantEntity
import com.tide.data.db.TideDatabase
import com.tide.domain.learn.MerchantNormalizer
import com.tide.domain.model.MerchantRule
import com.tide.domain.repo.MerchantRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MerchantRepositoryImpl @Inject constructor(
    private val db: TideDatabase,
    private val normalizer: MerchantNormalizer,
) : MerchantRepository {

    override fun observeAll(): Flow<List<MerchantRule>> =
        combine(db.merchants().observeMerchants(), db.merchants().observeAliases()) { merchants, aliases ->
            val byMerchant = aliases.groupBy { it.merchantName }
            merchants.map { m -> MerchantRule(m.name, m.category, byMerchant[m.name].orEmpty().map { it.alias }) }
        }

    override suspend fun setRule(merchant: String, category: String) {
        val name = merchant.trim()
        if (name.isEmpty()) return
        db.withTransaction {
            db.merchants().upsertMerchant(MerchantEntity(name, category))
            // Payments of this merchant that are still waiting for a tag take the rule straight away.
            db.txns().applyRule(name, category)
        }
    }

    override suspend fun merge(from: String, into: String) {
        if (from == into) return
        db.withTransaction {
            val source = db.merchants().getMerchant(from)
            if (db.merchants().getMerchant(into) == null) {
                db.merchants().upsertMerchant(MerchantEntity(into, source?.category ?: "Shopping"))
            }
            db.merchants().moveAliases(from, into)
            db.merchants().upsertAlias(AliasEntity(from, into))
            db.merchants().deleteMerchant(from)
            db.txns().renameMerchant(from, into, normalizer.normalize(into))
        }
    }
}
