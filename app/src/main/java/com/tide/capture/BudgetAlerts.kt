package com.tide.capture

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tide.IntentActions
import com.tide.R
import com.tide.data.db.TideDatabase
import com.tide.domain.model.Direction
import com.tide.domain.model.Money
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts one gentle alert each time a category crosses its warn percent or its limit.
 * Called after a payment becomes tagged. Works out the crossing from this payment's amount,
 * so it fires once per crossing and not on every later payment.
 */
@Singleton
class BudgetAlerts @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: TideDatabase,
) {
    suspend fun check(txnId: Long, nowMillis: Long = System.currentTimeMillis()) {
        val txn = db.txns().get(txnId) ?: return
        if (txn.status != "OK" || txn.direction != Direction.DEBIT.name) return
        val category = txn.category ?: return
        val info = db.categories().get(category) ?: return
        if (info.limitPaise <= 0) return

        val from = CaptureLabels.monthStart(nowMillis)
        val to = CaptureLabels.nextMonthStart(nowMillis)
        if (txn.occurredAt < from || txn.occurredAt >= to) return
        val spent = db.txns().categorySpent(category, from, to)
        val before = spent - (txn.sharePaise ?: txn.amountPaise)
        val warnAt = info.limitPaise * info.warnPercent / 100

        when {
            before <= info.limitPaise && spent > info.limitPaise -> post(
                category,
                "$category is over its limit",
                "${Money.format(spent)} of ${Money.format(info.limitPaise)} this month.",
            )
            before < warnAt && spent >= warnAt -> post(
                category,
                "${info.warnPercent}% of your $category limit used",
                "${Money.format(spent)} of ${Money.format(info.limitPaise)} this month.",
            )
        }
    }

    private fun post(category: String, title: String, text: String) {
        if (!Permissions.notificationsGranted(context)) return
        val open = Intent().setClassName(context.packageName, "com.tide.ui.MainActivity")
            .setAction(IntentActions.BUDGETS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(
            context, category.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, NotificationChannels.ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(ALERT_BASE + category.hashCode(), n)
        } catch (_: SecurityException) {
            // Notification permission was revoked between the check and the call.
        }
    }

    private companion object {
        const val ALERT_BASE = 200_000
    }
}
