package com.tide.quickadd

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tide.capture.CaptureEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Brings the quick-add triggers back after a restart or an app update, if they were on. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val s = CaptureEntryPoint.get(app).settings().settings.first()
                if (s.bubbleEnabled || s.shakeEnabled || s.backTapEnabled) QuickTriggerService.start(app)
            } finally {
                pending.finish()
            }
        }
    }
}
