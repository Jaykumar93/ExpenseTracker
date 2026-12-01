package com.tide.domain.model

/** Shared domain models. Pure Kotlin, no Android imports, so they are unit-testable on the JVM. */

enum class Direction { DEBIT, CREDIT }
enum class TxnStatus { OK, GUESS, NONE }
enum class TaggedBy { NONE, USER, HABIT, MERCHANT_RULE }
enum class PayMode { UPI, CARD, CASH, OTHER }
enum class Source { SMS, NOTIFICATION, MANUAL }
enum class PopupStyle { ASK, AUTO }

/** The fixed category list. Names are the stable keys used everywhere. */
object Categories {
    val ALL = listOf("Food", "Transport", "Groceries", "Bills", "Shopping", "Fun", "Health")
}

data class Txn(
    val id: Long,
    val amountPaise: Long,
    val direction: Direction,
    /** Clean display name, for example "Swiggy". */
    val merchant: String,
    /** Merchant text exactly as parsed, for example "SWIGGY*8812". */
    val rawMerchant: String,
    /** Confirmed category, or null while untagged. */
    val category: String?,
    /** Suggested category while status is GUESS. */
    val guessCategory: String?,
    /** 0 to 100. */
    val confidence: Int,
    val status: TxnStatus,
    val taggedBy: TaggedBy,
    val occurredAt: Long,
    val accountTail: String?,
    val refNo: String?,
    val payMode: PayMode,
    val note: String,
    val excludeFromAllowance: Boolean,
    val hasSms: Boolean,
    val hasNotification: Boolean,
    /** Only present if the user turned on "Keep original message text". */
    val originalText: String?,
    /** Your share in paise if the payment was split with others. Null means the whole amount is yours. */
    val sharePaise: Long? = null,
    /** True once the people you paid for have paid you back. */
    val owedSettled: Boolean = false,
    /** Start of the first covered day (epoch ms) when the payment is spread over several days. */
    val spreadStartMillis: Long = 0L,
    /** Days the payment is spread over. 1 means it counts on the day it was paid. */
    val spreadDays: Int = 1,
) {
    /** What counts toward your spending: your share if split, otherwise the whole payment. */
    val myPaise: Long get() = sharePaise ?: amountPaise

    /** Still owed to you by the people you paid for. Zero when not split or already paid back. */
    val owedPaise: Long get() = if (sharePaise != null && !owedSettled) amountPaise - sharePaise else 0L

    /** Category to show: confirmed one, else the guess. */
    val displayCategory: String? get() = if (status == TxnStatus.OK) category else guessCategory
}

data class NewExpense(
    val amountPaise: Long,
    val category: String,
    val merchant: String,
    val note: String = "",
    val payMode: PayMode = PayMode.CASH,
    val occurredAt: Long = System.currentTimeMillis(),
)

data class CategoryInfo(
    val name: String,
    val limitPaise: Long,
    /** Percent of the limit at which a warning is raised, for example 80. */
    val warnPercent: Int = 80,
)

data class Habit(
    val id: Long,
    val name: String,
    /** java.time.DayOfWeek values 1 (Monday) to 7 (Sunday). */
    val weekdays: Set<Int>,
    val startHour: Int,
    val endHour: Int,
    val minPaise: Long,
    val maxPaise: Long,
    val category: String,
    val support: Int,
    /** 0 to 100. */
    val confidence: Int,
    val active: Boolean,
    /** Hours of day (0 to 24, fractional) of past occurrences, for the small timeline. */
    val sampleHours: List<Float> = emptyList(),
)

data class RecurringCandidate(
    val merchant: String,
    val amountPaise: Long,
    val dayOfMonth: Int,
    val category: String,
    val occurrences: Int,
)

data class MerchantRule(
    val name: String,
    val category: String,
    val aliases: List<String>,
)

data class UnreadableMessage(
    val id: Long,
    val sender: String,
    val receivedAt: Long,
    val amountPaise: Long?,
)

data class Settings(
    val smsEnabled: Boolean = true,
    val notificationAccessEnabled: Boolean = true,
    val popupStyle: PopupStyle = PopupStyle.ASK,
    val appLock: Boolean = false,
    val keepOriginalText: Boolean = false,
    /** Confidence (percent) at or above which a payment is saved without asking. */
    val autoSaveThreshold: Int = 90,
    val rolloverEnabled: Boolean = true,
    val dayBudgetPaise: Long = 170_000,
    val monthBudgetPaise: Long = 3_400_000,
    /** Unspent allowance moves to the next day and overspending is taken off it. Off by default. */
    val carryForwardEnabled: Boolean = false,
    /** First day (start of day, epoch ms) that counts for carry-forward. Set when it is switched on. */
    val carryStartMillis: Long = 0L,
    val wakeStartHour: Int = 7,
    val wakeEndHour: Int = 23,
    val onboardingDone: Boolean = false,
    val backupEnabled: Boolean = false,
    /** Floating quick-add button drawn over other apps. */
    val bubbleEnabled: Boolean = false,
    /** Shake the phone to open the quick-add card. */
    val shakeEnabled: Boolean = false,
    /** 0 light, 1 medium, 2 hard. */
    val shakeSensitivity: Int = 1,
    /** Payments before this time (epoch ms) are never imported. 0 means not set yet; set on first scan. */
    val trackFromMillis: Long = 0L,
    /** Experimental: double tap on the back of the phone. */
    val backTapEnabled: Boolean = false,
    /** 0 light, 1 medium, 2 hard. */
    val backTapSensitivity: Int = 1,
    /** True once the user has signed in or chosen to skip the sign-in screen. */
    val loginDone: Boolean = false,
    val accountName: String = "",
    val accountEmail: String = "",
    /** True once the profile step was saved or skipped. */
    val profileDone: Boolean = false,
    /** ISO date, for example 1995-03-12. Empty when not given. */
    val birthDate: String = "",
    val phone: String = "",
    val city: String = "",
    val monthlyIncomePaise: Long = 0L,
    /** Salted password hash for the local email account. Empty for a Google-only account. */
    val passwordSalt: String = "",
    val passwordHash: String = "",
    /** True once Google is connected (its email matches the account email). */
    val googleLinked: Boolean = false,
    /** True while someone is signed in. Signing out keeps the account but ends the session. */
    val sessionActive: Boolean = false,
)

/** Money helpers. Money is always integer paise. */
object Money {
    fun rupees(paise: Long): Long = paise / 100
    fun paise(rupees: Long): Long = rupees * 100

    /** "₹1,190" for whole rupees, "₹1,190.50" if there are paise. Indian digit grouping. */
    fun format(paise: Long): String {
        val neg = paise < 0
        val abs = kotlin.math.abs(paise)
        val r = abs / 100
        val p = (abs % 100).toInt()
        val s = r.toString()
        val grouped = if (s.length <= 3) s else {
            val last3 = s.takeLast(3)
            val rest = s.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
            "$rest,$last3"
        }
        val body = if (p == 0) grouped else "$grouped." + p.toString().padStart(2, '0')
        return (if (neg) "−" else "") + "₹" + body
    }
}
