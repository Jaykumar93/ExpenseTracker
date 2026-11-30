package com.tide.capture

import android.content.Context
import androidx.room.withTransaction
import com.tide.data.db.SeenKeyEntity
import com.tide.data.db.TideDatabase
import com.tide.data.db.TxnEntity
import com.tide.data.db.UnreadableEntity
import com.tide.data.db.toKey
import com.tide.domain.dedupe.Deduper
import com.tide.domain.dedupe.MatchResult
import com.tide.domain.learn.CategorySuggester
import com.tide.domain.learn.MerchantNormalizer
import com.tide.domain.learn.Sample
import com.tide.domain.learn.Suggestion
import com.tide.domain.model.Direction
import com.tide.domain.model.MerchantRule
import com.tide.domain.model.PayMode
import com.tide.domain.model.PopupStyle
import com.tide.domain.model.Settings
import com.tide.domain.model.Source
import com.tide.domain.model.TaggedBy
import com.tide.domain.model.TxnStatus
import com.tide.domain.parse.MessageParser
import com.tide.domain.parse.ParseResult
import com.tide.domain.parse.ParsedTxn
import com.tide.domain.repo.SettingsRepository
import com.tide.widgets.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The capture pipeline: parse, skip messages already seen, pair with the other half of a payment
 * or add a new one, suggest a category, save, then tell the user.
 *
 * Work is serialised with a mutex so a bank SMS and a UPI-app notification for the same payment
 * that arrive at the same moment are paired rather than both added.
 */
@Singleton
class CaptureOrchestrator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: TideDatabase,
    private val parser: MessageParser,
    private val deduper: Deduper,
    private val suggester: CategorySuggester,
    private val normalizer: MerchantNormalizer,
    private val settingsRepo: SettingsRepository,
    private val alerts: BudgetAlerts,
) {
    /** What happened to one incoming message. */
    data class Outcome(val txnId: Long?, val created: Boolean)

    private val mutex = Mutex()

    suspend fun handleSms(sender: String, body: String, receivedAt: Long, smsId: Long?): Long? =
        handleSmsDetailed(sender, body, receivedAt, smsId, quiet = false).txnId

    /** [quiet] = true is used for inbox rescans: old payments are saved without a pop-up. */
    suspend fun handleSmsDetailed(sender: String, body: String, receivedAt: Long, smsId: Long?, quiet: Boolean): Outcome {
        val settings = settingsRepo.settings.first()
        if (!settings.smsEnabled) return Outcome(null, false)
        val key = CaptureLabels.fingerprint("sms", sender, body)
        val result = parser.parseSms(sender, body, receivedAt, smsId)
        return process(result, key, receivedAt, settings, quiet)
    }

    suspend fun handleNotification(pkg: String, title: String?, text: String?, postedAt: Long, key: String): Long? {
        val settings = settingsRepo.settings.first()
        if (!settings.notificationAccessEnabled) return null
        val fingerprint = CaptureLabels.fingerprint("notif", pkg, "${title.orEmpty()}|${text.orEmpty()}")
        val result = parser.parseNotification(pkg, title, text, postedAt, key)
        return process(result, fingerprint, postedAt, settings, quiet = false).txnId
    }

    private suspend fun process(result: ParseResult, key: String, at: Long, s: Settings, quiet: Boolean): Outcome =
        mutex.withLock {
            val seen = db.seenKeys()
            if (seen.countNear(key, at - SEEN_WINDOW_MS, at + SEEN_WINDOW_MS) > 0) {
                return@withLock Outcome(null, false)
            }
            when (result) {
                is ParseResult.Ignored -> Outcome(null, false)
                is ParseResult.Unreadable -> {
                    db.withTransaction {
                        seen.insert(SeenKeyEntity(hash = key, at = at))
                        db.unreadable().insert(
                            UnreadableEntity(sender = result.sender, receivedAt = result.receivedAt, amountPaise = result.amountPaise),
                        )
                    }
                    refreshWidgets()
                    Outcome(null, false)
                }
                is ParseResult.Parsed -> saveParsed(result.txn, key, at, s, quiet)
            }
        }

    private suspend fun saveParsed(p: ParsedTxn, key: String, at: Long, s: Settings, quiet: Boolean): Outcome {
        var event: CaptureEvent? = null
        val outcome = db.withTransaction {
            db.seenKeys().insert(SeenKeyEntity(hash = key, at = at))
            val dao = db.txns()

            val nearby = dao.between(p.occurredAt - PAIR_LOOKUP_MS, p.occurredAt + PAIR_LOOKUP_MS)
            val byRef = p.refNo?.let { dao.findByRef(it) }
            val existing = (nearby + listOfNotNull(byRef)).distinctBy { it.id }

            when (val m = deduper.match(p, existing.map { it.toKey() })) {
                is MatchResult.Pair -> {
                    val target = existing.firstOrNull { it.id == m.existingId }
                    if (target != null) mergeInto(target, p, s)
                    Outcome(m.existingId, false)
                }
                MatchResult.New -> {
                    val built = buildNew(p, s, quiet)
                    val id = dao.insert(built.entity)
                    if (id == -1L) {
                        // Unique reference number already saved: this is the same payment.
                        Outcome(p.refNo?.let { dao.findByRef(it)?.id }, false)
                    } else {
                        if (!quiet && p.direction == Direction.DEBIT) {
                            event = CaptureEvent(
                                txnId = id,
                                merchant = built.entity.merchant,
                                amountPaise = p.amountPaise,
                                source = p.source,
                                suggestedCategory = built.shownCategory,
                                confidence = built.entity.confidence,
                                reason = built.suggestion?.reason,
                                autoSaved = built.autoSaved,
                                receivedAt = p.occurredAt,
                                sourceLabel = sourceLabel(p),
                            )
                        }
                        Outcome(id, true)
                    }
                }
            }
        }

        val id = outcome.txnId
        if (outcome.created && id != null) {
            refreshWidgets()
            event?.let { ev ->
                CaptureEvents.emit(ev)
                runCatching { CapturePresenter.present(context, ev) }
            }
            if (p.direction == Direction.DEBIT) runCatching { alerts.check(id) }
        }
        return outcome
    }

    private class Built(val entity: TxnEntity, val suggestion: Suggestion?, val autoSaved: Boolean, val shownCategory: String?)

    private suspend fun buildNew(p: ParsedTxn, s: Settings, quiet: Boolean): Built {
        val raw = p.merchantRaw?.trim()?.takeIf { it.isNotEmpty() }
        val display = if (raw != null) normalizer.display(raw) else fallbackName(p)
        val norm = normalizer.normalize(raw ?: display)
        val keepText = s.keepOriginalText && p.source == Source.SMS

        fun entity(
            category: String?, guess: String?, confidence: Int, status: TxnStatus, taggedBy: TaggedBy,
        ) = TxnEntity(
            amountPaise = p.amountPaise,
            direction = p.direction.name,
            merchant = display,
            rawMerchant = raw ?: "",
            normMerchant = norm,
            category = category,
            guessCategory = guess,
            confidence = confidence,
            status = status.name,
            taggedBy = taggedBy.name,
            occurredAt = p.occurredAt,
            accountTail = p.accountTail,
            refNo = p.refNo,
            payMode = p.payMode.name,
            note = "",
            excludeFromAllowance = false,
            hasSms = p.source == Source.SMS,
            hasNotification = p.source == Source.NOTIFICATION,
            originalText = if (keepText) p.originalText else null,
        )

        // Credits (refunds, income) are saved as done; they never ask for a category.
        if (p.direction == Direction.CREDIT) {
            return Built(entity(null, null, 0, TxnStatus.OK, TaggedBy.NONE), null, false, null)
        }

        val suggestion = suggest(raw ?: display, p.amountPaise, p.occurredAt)
        val sure = suggestion != null && suggestion.confidence >= s.autoSaveThreshold
        // "Save when sure" saves on its own. A quiet rescan also saves sure payments so old
        // history does not flood the review list.
        val autoSave = sure && (s.popupStyle == PopupStyle.AUTO || quiet)
        val taggedBy = if (suggestion?.habitName != null) TaggedBy.HABIT else TaggedBy.MERCHANT_RULE

        val built = when {
            suggestion != null && autoSave ->
                entity(suggestion.category, suggestion.category, suggestion.confidence, TxnStatus.OK, taggedBy)
            suggestion != null && suggestion.confidence >= ASK_WITH_GUESS_FROM ->
                entity(null, suggestion.category, suggestion.confidence, TxnStatus.GUESS, TaggedBy.NONE)
            else ->
                entity(null, null, suggestion?.confidence ?: 0, TxnStatus.NONE, TaggedBy.NONE)
        }
        val shown = suggestion?.takeIf { it.confidence >= ASK_WITH_GUESS_FROM }?.category
        return Built(built, suggestion, autoSave, shown)
    }

    /** Second half of a payment arrives: fill in what the first half did not have. */
    private suspend fun mergeInto(e: TxnEntity, p: ParsedTxn, s: Settings) {
        val dao = db.txns()
        var ref = e.refNo
        if (ref == null && p.refNo != null && dao.findByRef(p.refNo) == null) ref = p.refNo

        var merchant = e.merchant
        var rawMerchant = e.rawMerchant
        var norm = e.normMerchant
        val newRaw = p.merchantRaw?.trim()?.takeIf { it.isNotEmpty() }
        if (newRaw != null) {
            val missing = e.rawMerchant.isBlank()
            // The UPI app has the friendlier payee name; the SMS has the reference and account.
            if (p.source == Source.NOTIFICATION || missing) {
                merchant = normalizer.display(newRaw)
                rawMerchant = newRaw
                norm = normalizer.normalize(newRaw)
            }
        }

        var updated = e.copy(
            refNo = ref,
            accountTail = e.accountTail ?: p.accountTail,
            merchant = merchant,
            rawMerchant = rawMerchant,
            normMerchant = norm,
            hasSms = e.hasSms || p.source == Source.SMS,
            hasNotification = e.hasNotification || p.source == Source.NOTIFICATION,
            originalText = e.originalText ?: if (s.keepOriginalText && p.source == Source.SMS) p.originalText else null,
        )

        // A better merchant name may give a better guess while the payment is still untagged.
        if (updated.status != TxnStatus.OK.name && updated.direction == Direction.DEBIT.name && merchant != e.merchant) {
            val sug = suggest(rawMerchant.ifBlank { merchant }, updated.amountPaise, updated.occurredAt)
            if (sug != null && sug.confidence >= ASK_WITH_GUESS_FROM) {
                updated = updated.copy(guessCategory = sug.category, confidence = sug.confidence, status = TxnStatus.GUESS.name)
            }
        }
        dao.update(updated)
    }

    private suspend fun suggest(merchantRaw: String?, amountPaise: Long, at: Long): Suggestion? {
        val aliases = db.merchants().getAliases().groupBy { it.merchantName }
        val rules = db.merchants().getMerchants().map { m ->
            MerchantRule(m.name, m.category, aliases[m.name].orEmpty().map { it.alias })
        }
        val history = db.txns().taggedSamples().map { Sample(it.merchant, it.category, it.occurredAt, it.amountPaise) }
        return suggester.suggest(merchantRaw, amountPaise, at, rules, history)
    }

    private fun fallbackName(p: ParsedTxn): String = when (p.payMode) {
        PayMode.UPI -> "Unknown UPI"
        PayMode.CARD -> "Card payment"
        else -> "Bank payment"
    }

    private fun sourceLabel(p: ParsedTxn): String {
        val who = if (p.source == Source.NOTIFICATION) CaptureLabels.packageLabel(p.sender) ?: p.sender
        else CaptureLabels.senderLabel(p.sender)
        return who + " · " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(p.occurredAt)).lowercase(Locale.getDefault())
    }

    private fun refreshWidgets() {
        runCatching { WidgetUpdater.refresh(context) }
    }

    private companion object {
        /** The same message seen again within this window is a duplicate (live receive then rescan, or a reposted notification). */
        const val SEEN_WINDOW_MS = 2 * 60_000L
        /** Existing payments this close in time are candidates for pairing. The Deduper applies the exact 10 minute rule. */
        const val PAIR_LOOKUP_MS = 60 * 60_000L
        /** Below this confidence there is no guess to show; the app just asks. */
        const val ASK_WITH_GUESS_FROM = 50
    }
}
