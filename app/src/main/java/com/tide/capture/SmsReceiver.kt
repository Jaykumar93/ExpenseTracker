package com.tide.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Receives incoming SMS and hands each message to the capture pipeline. */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (parts.isEmpty()) return

        // A long message arrives in several parts from the same sender. Join them back together.
        val messages = parts.filterNotNull()
            .groupBy { it.originatingAddress.orEmpty() }
            .map { (sender, list) ->
                Triple(sender, list.joinToString("") { it.messageBody.orEmpty() }, list.first().timestampMillis)
            }
            .filter { it.first.isNotEmpty() && it.second.isNotEmpty() }
        if (messages.isEmpty()) return

        val pending = goAsync()
        val orchestrator = CaptureEntryPoint.get(context).orchestrator()
        scope.launch {
            try {
                for ((sender, body, timestamp) in messages) {
                    runCatching { orchestrator.handleSms(sender, body, timestamp, null) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
