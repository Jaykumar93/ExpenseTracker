package com.tide.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.tide.IntentActions
import com.tide.ui.MainActivity

/**
 * Intents that open MainActivity. Each carries a distinct data URI so that PendingIntents
 * created for different widget buttons never collapse into one.
 */
internal object WidgetIntents {
    private const val FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP

    fun openApp(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            data = Uri.parse("tide://open")
            flags = FLAGS
        }

    fun addExpense(context: Context, category: String? = null): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = IntentActions.ADD_EXPENSE
            data = Uri.parse("tide://add" + (category?.let { "/" + Uri.encode(it) } ?: ""))
            if (category != null) putExtra(IntentActions.EXTRA_CATEGORY, category)
            flags = FLAGS
        }

    fun budgets(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = IntentActions.BUDGETS
            data = Uri.parse("tide://budgets")
            flags = FLAGS
        }
}
