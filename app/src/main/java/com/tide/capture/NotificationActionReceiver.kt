package com.tide.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tide.domain.model.TaggedBy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Handles the category, Undo and similar buttons on capture notifications. */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val txnId = intent.getLongExtra(EXTRA_TXN_ID, -1L)
        if (txnId < 0) return
        val action = intent.action ?: return
        val pending = goAsync()
        val repo = CaptureEntryPoint.get(context).transactions()
        scope.launch {
            try {
                when (action) {
                    ACTION_SAVE -> intent.getStringExtra(EXTRA_CATEGORY)?.let { repo.setCategory(txnId, it, TaggedBy.USER) }
                    ACTION_UNDO -> repo.undoAutoSave(txnId)
                }
            } finally {
                NotificationFallback.cancel(context, txnId)
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SAVE = "com.tide.action.NOTIF_SAVE"
        const val ACTION_UNDO = "com.tide.action.NOTIF_UNDO"
        const val EXTRA_TXN_ID = "txn_id"
        const val EXTRA_CATEGORY = "category"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
