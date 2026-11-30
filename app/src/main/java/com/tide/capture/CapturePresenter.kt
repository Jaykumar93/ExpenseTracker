package com.tide.capture

import android.content.Context
import com.tide.overlay.OverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shows a captured payment to the user. Overlay card or pill when the "display over other apps"
 * permission is granted and the window can be drawn, otherwise a heads-up notification.
 * Either way the payment is already saved, so ignoring it just leaves it in the review list.
 */
object CapturePresenter {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    suspend fun present(context: Context, event: CaptureEvent) {
        val app = context.applicationContext
        val repo = CaptureEntryPoint.get(app).transactions()

        val shown = Permissions.overlayGranted(app) && withContext(Dispatchers.Main) {
            runCatching {
                if (event.autoSaved) {
                    OverlayController.showPill(app, event, onUndo = {
                        scope.launch { repo.undoAutoSave(event.txnId) }
                    })
                } else {
                    OverlayController.showCard(
                        app, event,
                        onSave = { category, note, people, spread ->
                            scope.launch {
                                repo.setCategory(event.txnId, category)
                                com.tide.domain.model.Split.equalShare(event.amountPaise, people)?.let { repo.setSplit(event.txnId, it, false) }
                                spread.resolve(event.receivedAt)?.let { (start, days) -> repo.setSpread(event.txnId, start, days) }
                                if (note.isNotBlank()) {
                                    repo.get(event.txnId)?.let {
                                        repo.update(event.txnId, it.merchant, category, note.trim(), it.excludeFromAllowance)
                                    }
                                }
                            }
                        },
                        onLater = { /* stays in the review list */ },
                    )
                }
            }.getOrDefault(false)
        }

        if (!shown) {
            if (event.autoSaved) NotificationFallback.postSaved(app, event) else NotificationFallback.postAsk(app, event)
        }
    }
}
