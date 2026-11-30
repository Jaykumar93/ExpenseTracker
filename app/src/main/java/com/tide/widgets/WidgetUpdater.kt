package com.tide.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Refreshes all three widgets. Cheap to call: bursts of calls are merged into one update
 * a moment later. Safe from any thread, never throws.
 */
object WidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    @Synchronized
    fun refresh(context: Context) {
        val app = context.applicationContext
        job?.cancel()
        job = scope.launch {
            try {
                delay(300)
                TodayWidget().updateAll(app)
                QuickAddWidget().updateAll(app)
                BudgetsWidget().updateAll(app)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // A widget that is not on the home screen, or a transient failure, must never crash the app.
            }
        }
    }
}
