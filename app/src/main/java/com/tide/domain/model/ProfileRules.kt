package com.tide.domain.model

import java.time.LocalDate
import java.time.Period

/** Checks for the optional profile details. Each returns an error message, or null when the entry is fine or empty. */
object ProfileRules {
    fun phoneError(phone: String): String? {
        if (phone.isEmpty()) return null
        val ok = phone.length == 10 && phone.all { it.isDigit() } && phone[0] in '6'..'9'
        return if (ok) null else "Enter a 10 digit mobile number"
    }

    fun birthDateError(date: LocalDate?, today: LocalDate): String? = when {
        date == null -> null
        date.isAfter(today) -> "Birth date can't be in the future"
        date.year < 1900 -> "Enter a valid birth date"
        else -> null
    }

    fun age(birth: LocalDate, today: LocalDate): Int = Period.between(birth, today).years

    /** Up to two initials for the avatar, for example "Jay Kumar" gives "JK". */
    fun initials(name: String): String =
        name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "T" }

    /** First name for the Home greeting. */
    fun firstName(name: String): String = name.trim().substringBefore(' ')

    fun nameError(name: String): String? = if (name.isBlank()) "Enter your name" else null

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun emailError(email: String): String? = if (EMAIL.matches(email.trim())) null else "Enter a valid email address"

    fun passwordError(password: String): String? = when {
        password.length < 8 -> "Use at least 8 characters"
        password.none { it.isLetter() } || password.none { it.isDigit() } -> "Use letters and numbers"
        else -> null
    }

    /** A rough daily allowance from monthly income: one thirtieth, in paise. */
    fun dailyFromMonthly(monthlyPaise: Long): Long = monthlyPaise / 30
}
