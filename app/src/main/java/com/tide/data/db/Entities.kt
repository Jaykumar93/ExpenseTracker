package com.tide.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Room tables. Money is integer paise. Enums are stored as their names. */

@Entity(
    tableName = "txns",
    indices = [
        Index("occurredAt"),
        Index("status"),
        Index(value = ["refNo"], unique = true), // SQLite allows many NULLs in a unique index
    ],
)
data class TxnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountPaise: Long,
    val direction: String,
    val merchant: String,
    val rawMerchant: String,
    val normMerchant: String,
    val category: String?,
    val guessCategory: String?,
    val confidence: Int,
    val status: String,
    val taggedBy: String,
    val occurredAt: Long,
    val accountTail: String?,
    val refNo: String?,
    val payMode: String,
    val note: String,
    val excludeFromAllowance: Boolean,
    val hasSms: Boolean,
    val hasNotification: Boolean,
    val originalText: String?,
    /** Your share in paise when the payment was split with others. Null means the whole amount is yours. */
    @ColumnInfo(defaultValue = "NULL") val sharePaise: Long? = null,
    /** True once the people you paid for have paid you back. */
    @ColumnInfo(defaultValue = "0") val owedSettled: Boolean = false,
    /** Start of the first day a spread payment covers (epoch ms). Only meaningful when spreadDays is above 1. */
    @ColumnInfo(defaultValue = "0") val spreadStart: Long = 0L,
    /** How many days the payment is spread over. 1 means it counts on the day it was paid. */
    @ColumnInfo(defaultValue = "1") val spreadDays: Int = 1,
)

/** A merchant the user taught Tide ("Always tag Swiggy as Food"). */
@Entity(tableName = "merchants")
data class MerchantEntity(
    @PrimaryKey val name: String,
    val category: String,
)

@Entity(tableName = "merchant_aliases", indices = [Index("merchantName")])
data class AliasEntity(
    @PrimaryKey val alias: String,
    val merchantName: String,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val limitPaise: Long,
    val warnPercent: Int,
    val sortOrder: Int,
)

@Entity(tableName = "habits", indices = [Index(value = ["habitKey"], unique = true)])
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Stable identity across refreshes: category, weekdays and hour window. */
    val habitKey: String,
    val name: String,
    /** Comma separated DayOfWeek numbers 1..7. */
    val weekdays: String,
    val startHour: Int,
    val endHour: Int,
    val minPaise: Long,
    val maxPaise: Long,
    val category: String,
    val support: Int,
    val confidence: Int,
    val active: Boolean,
    /** True once the user chose "Forget". A refresh never brings it back. */
    val forgotten: Boolean,
    /** Comma separated hours of day. */
    val sampleHours: String,
)

@Entity(tableName = "habit_candidates")
data class CandidateEntity(
    /** normalised merchant plus day of month. */
    @PrimaryKey val candidateKey: String,
    val merchant: String,
    val amountPaise: Long,
    val dayOfMonth: Int,
    val category: String,
    val occurrences: Int,
    val dismissed: Boolean,
    val accepted: Boolean,
)

/** Money-shaped messages that could not be understood. Stores no message text. */
@Entity(tableName = "unreadable")
data class UnreadableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val receivedAt: Long,
    val amountPaise: Long?,
)

/** Fingerprints of messages already handled, so a rescan never adds the same one twice. */
@Entity(tableName = "seen_keys", indices = [Index("hash")])
data class SeenKeyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hash: String,
    val at: Long,
)

/** Query result used for learning. */
data class SampleRow(
    val merchant: String,
    val category: String,
    val occurredAt: Long,
    val amountPaise: Long,
)
