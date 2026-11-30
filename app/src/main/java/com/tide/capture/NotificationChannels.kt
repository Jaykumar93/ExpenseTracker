package com.tide.capture

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val CAPTURE = "capture"
    const val ALERTS = "alerts"

    /** Creates the notification channels. Safe to call on every start. */
    fun ensure(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CAPTURE, "Payment capture", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Asks for a category when a payment is detected"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(ALERTS, "Budget alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A gentle heads-up when a category is close to its limit"
            },
        )
    }
}
