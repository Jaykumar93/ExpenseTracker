package com.tide.data.db

import com.tide.domain.model.CategoryInfo
import com.tide.domain.model.Direction
import com.tide.domain.model.Habit
import com.tide.domain.model.PayMode
import com.tide.domain.model.RecurringCandidate
import com.tide.domain.model.TaggedBy
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import com.tide.domain.model.UnreadableMessage
import com.tide.domain.dedupe.TxnKey

private inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

fun TxnEntity.toDomain(): Txn = Txn(
    id = id,
    amountPaise = amountPaise,
    direction = enumOr(direction, Direction.DEBIT),
    merchant = merchant,
    rawMerchant = rawMerchant,
    category = category,
    guessCategory = guessCategory,
    confidence = confidence,
    status = enumOr(status, TxnStatus.NONE),
    taggedBy = enumOr(taggedBy, TaggedBy.NONE),
    occurredAt = occurredAt,
    accountTail = accountTail,
    refNo = refNo,
    payMode = enumOr(payMode, PayMode.OTHER),
    note = note,
    excludeFromAllowance = excludeFromAllowance,
    hasSms = hasSms,
    hasNotification = hasNotification,
    originalText = originalText,
    sharePaise = sharePaise,
    owedSettled = owedSettled,
    spreadStartMillis = spreadStart,
    spreadDays = spreadDays,
)

fun TxnEntity.toKey(): TxnKey = TxnKey(
    id = id,
    amountPaise = amountPaise,
    direction = enumOr(direction, Direction.DEBIT),
    refNo = refNo,
    hasSms = hasSms,
    hasNotification = hasNotification,
    occurredAt = occurredAt,
)

fun CategoryEntity.toDomain() = CategoryInfo(name = name, limitPaise = limitPaise, warnPercent = warnPercent)

fun UnreadableEntity.toDomain() = UnreadableMessage(id = id, sender = sender, receivedAt = receivedAt, amountPaise = amountPaise)

fun HabitEntity.toDomain() = Habit(
    id = id,
    name = name,
    weekdays = weekdays.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet(),
    startHour = startHour,
    endHour = endHour,
    minPaise = minPaise,
    maxPaise = maxPaise,
    category = category,
    support = support,
    confidence = confidence,
    active = active,
    sampleHours = sampleHours.split(',').mapNotNull { it.trim().toFloatOrNull() },
)

fun CandidateEntity.toDomain() = RecurringCandidate(
    merchant = merchant,
    amountPaise = amountPaise,
    dayOfMonth = dayOfMonth,
    category = category,
    occurrences = occurrences,
)
