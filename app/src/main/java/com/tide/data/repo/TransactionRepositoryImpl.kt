package com.tide.data.repo

import android.content.Context
import com.tide.capture.BudgetAlerts
import com.tide.data.db.TideDatabase
import com.tide.data.db.TxnEntity
import com.tide.data.db.toDomain
import com.tide.domain.learn.MerchantNormalizer
import com.tide.domain.model.Direction
import com.tide.domain.model.NewExpense
import com.tide.domain.model.TaggedBy
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import com.tide.domain.model.UnreadableMessage
import com.tide.domain.repo.TransactionRepository
import com.tide.widgets.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: TideDatabase,
    private val normalizer: MerchantNormalizer,
    private val alerts: BudgetAlerts,
) : TransactionRepository {

    private val dao get() = db.txns()

    override fun observeAll(): Flow<List<Txn>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: Long): Flow<Txn?> = dao.observe(id).map { it?.toDomain() }

    override fun observeNeedsTagging(): Flow<List<Txn>> =
        dao.observeNeedsTagging().map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(id: Long): Txn? = dao.get(id)?.toDomain()

    override suspend fun addManual(expense: NewExpense): Long {
        val merchant = expense.merchant.trim().ifBlank { "Cash expense" }
        val id = dao.insert(
            TxnEntity(
                amountPaise = expense.amountPaise,
                direction = Direction.DEBIT.name,
                merchant = merchant,
                rawMerchant = merchant,
                normMerchant = normalizer.normalize(merchant),
                category = expense.category,
                guessCategory = null,
                confidence = 100,
                status = TxnStatus.OK.name,
                taggedBy = TaggedBy.USER.name,
                occurredAt = expense.occurredAt,
                accountTail = null,
                refNo = null,
                payMode = expense.payMode.name,
                note = expense.note,
                excludeFromAllowance = false,
                hasSms = false,
                hasNotification = false,
                originalText = null,
            ),
        )
        afterChange(id)
        return id
    }

    override suspend fun confirmGuess(id: Long) {
        val e = dao.get(id) ?: return
        val guess = e.guessCategory ?: return
        if (e.status == TxnStatus.OK.name) return
        dao.update(e.copy(category = guess, status = TxnStatus.OK.name, taggedBy = TaggedBy.HABIT.name))
        afterChange(id)
    }

    override suspend fun setCategory(id: Long, category: String, taggedBy: TaggedBy) {
        val e = dao.get(id) ?: return
        dao.update(
            e.copy(
                category = category,
                guessCategory = null,
                status = TxnStatus.OK.name,
                taggedBy = taggedBy.name,
                confidence = if (taggedBy == TaggedBy.USER) 100 else e.confidence,
            ),
        )
        afterChange(id)
    }

    override suspend fun update(id: Long, merchant: String, category: String?, note: String, excludeFromAllowance: Boolean) {
        val e = dao.get(id) ?: return
        val name = merchant.trim().ifBlank { e.merchant }
        val tagged = category != null
        dao.update(
            e.copy(
                merchant = name,
                normMerchant = normalizer.normalize(name),
                category = category ?: e.category,
                guessCategory = if (tagged) null else e.guessCategory,
                status = if (tagged) TxnStatus.OK.name else e.status,
                taggedBy = if (tagged && category != e.category) TaggedBy.USER.name else e.taggedBy,
                note = note,
                excludeFromAllowance = excludeFromAllowance,
            ),
        )
        afterChange(id)
    }

    override suspend fun setSplit(id: Long, sharePaise: Long?, settled: Boolean) {
        val e = dao.get(id) ?: return
        val share = com.tide.domain.model.Split.validShare(e.amountPaise, sharePaise)
        dao.update(e.copy(sharePaise = share, owedSettled = share != null && settled))
        afterChange(id)
    }

    override suspend fun setSpread(id: Long, startMillis: Long, days: Int) {
        val e = dao.get(id) ?: return
        val valid = days in 2..com.tide.domain.model.Spread.MAX_DAYS
        dao.update(e.copy(spreadStart = if (valid) startMillis else 0L, spreadDays = if (valid) days else 1))
        afterChange(id)
    }

    override suspend fun delete(id: Long) {
        dao.delete(id)
        refreshWidgets()
    }

    override suspend fun undoAutoSave(id: Long) {
        val e = dao.get(id) ?: return
        val guess = e.guessCategory ?: e.category
        dao.update(
            e.copy(
                category = null,
                guessCategory = guess,
                status = if (guess != null) TxnStatus.GUESS.name else TxnStatus.NONE.name,
                taggedBy = TaggedBy.NONE.name,
            ),
        )
        refreshWidgets()
    }

    override fun observeUnreadable(): Flow<List<UnreadableMessage>> =
        db.unreadable().observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun dismissUnreadable(id: Long) {
        db.unreadable().delete(id)
        refreshWidgets()
    }

    private suspend fun afterChange(id: Long) {
        refreshWidgets()
        runCatching { alerts.check(id) }
    }

    private fun refreshWidgets() {
        runCatching { WidgetUpdater.refresh(context) }
    }
}
