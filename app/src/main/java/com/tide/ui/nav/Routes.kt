package com.tide.ui.nav

import android.net.Uri

/** Navigation route names. Main tabs show the floating nav; the rest are pushed screens. */
object Routes {
    const val HOME = "home"
    const val ACTIVITY_BASE = "activity"
    const val ACTIVITY = "activity?filter={filter}"
    const val BUDGETS = "budgets"
    const val INSIGHTS = "insights"
    const val TXN = "txn/{id}"
    const val HABITS = "habits"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
    const val QUICK_ADD = "quickadd"
    const val GESTURES = "gestures"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val PROFILE_SETUP = "profile_setup"
    const val PROFILE = "profile"

    const val FILTER_ALL = "All"
    const val FILTER_NEEDS_TAGGING = "Needs tagging"

    fun activity(filter: String = FILTER_ALL): String = "activity?filter=${Uri.encode(filter)}"
    fun txn(id: Long): String = "txn/$id"

    /** Routes (by base name) that show the floating bottom nav. */
    val MAIN_BASES = listOf(HOME, ACTIVITY_BASE, BUDGETS, INSIGHTS)

    fun isMain(route: String?): Boolean = route != null && MAIN_BASES.any { route == it || route.startsWith("$it?") }
    fun baseOf(route: String?): String? = MAIN_BASES.firstOrNull { route != null && (route == it || route.startsWith("$it?")) }
}
