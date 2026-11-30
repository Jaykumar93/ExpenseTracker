package com.tide.capture

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tide.IntentActions
import com.tide.R
import com.tide.domain.model.Money

/**
 * What the user sees when the pop-up permission is off, or the overlay could not be drawn:
 * a heads-up notification. Asking: up to three category buttons. Auto-saved: Undo and Change.
 */
object NotificationFallback {

    fun postAsk(context: Context, event: CaptureEvent) {
        val choices = (listOfNotNull(event.suggestedCategory) + listOf("Food", "Groceries", "Transport", "Bills"))
            .distinct().take(3)
        val builder = base(context, event)
            .setContentTitle("${Money.format(event.amountPaise)} at ${event.merchant}")
            .setContentText(
                if (event.suggestedCategory != null) "Looks like ${event.suggestedCategory}. Tap a category to save."
                else "Tap a category to save it.",
            )
        choices.forEachIndexed { i, category ->
            builder.addAction(0, category, action(context, event, NotificationActionReceiver.ACTION_SAVE, category, i))
        }
        notify(context, event, builder)
    }

    fun postSaved(context: Context, event: CaptureEvent) {
        val category = event.suggestedCategory ?: "a category"
        val builder = base(context, event)
            .setContentTitle("Saved: ${Money.format(event.amountPaise)} at ${event.merchant}")
            .setContentText("Saved as $category. Undo?")
            .addAction(0, "Undo", action(context, event, NotificationActionReceiver.ACTION_UNDO, null, 0))
            .addAction(0, "Change", openTxnIntent(context, event.txnId, 1))
        notify(context, event, builder)
    }

    fun cancel(context: Context, txnId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationId(txnId))
    }

    private fun base(context: Context, event: CaptureEvent): NotificationCompat.Builder =
        NotificationCompat.Builder(context, NotificationChannels.CAPTURE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setSubText(event.sourceLabel)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(openTxnIntent(context, event.txnId, 9))

    private fun notify(context: Context, event: CaptureEvent, builder: NotificationCompat.Builder) {
        if (!Permissions.notificationsGranted(context)) return
        try {
            NotificationManagerCompat.from(context).notify(notificationId(event.txnId), builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call.
        }
    }

    private fun action(context: Context, event: CaptureEvent, what: String, category: String?, slot: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = what
            putExtra(NotificationActionReceiver.EXTRA_TXN_ID, event.txnId)
            if (category != null) putExtra(NotificationActionReceiver.EXTRA_CATEGORY, category)
        }
        return PendingIntent.getBroadcast(
            context, requestCode(event.txnId, slot), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun openTxnIntent(context: Context, txnId: Long, slot: Int): PendingIntent {
        val intent = Intent().setClassName(context.packageName, "com.tide.ui.MainActivity")
            .setAction(IntentActions.OPEN_TXN)
            .putExtra(IntentActions.EXTRA_TXN_ID, txnId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, requestCode(txnId, slot), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    internal fun notificationId(txnId: Long): Int = (txnId % 100_000).toInt()
    private fun requestCode(txnId: Long, slot: Int): Int = (txnId % 100_000).toInt() * 10 + slot
}
