package com.tide.capture

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Background safety nets: a periodic inbox rescan and a weekly habit refresh. */
object CaptureScheduler {
    private const val RESCAN = "tide_rescan"
    private const val HABITS = "tide_habits"

    fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(
            RESCAN, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RescanWorker>(30, TimeUnit.MINUTES).build(),
        )
        wm.enqueueUniquePeriodicWork(
            HABITS, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<HabitRefreshWorker>(7, TimeUnit.DAYS).build(),
        )
    }
}

/** Finds payments missed while the app was not running. */
class RescanWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ep = CaptureEntryPoint.get(applicationContext)
        runCatching { ep.scanner().scan() }
        return Result.success()
    }
}

/** Recomputes habits and recurring bills, and clears old message fingerprints. */
class HabitRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ep = CaptureEntryPoint.get(applicationContext)
        runCatching { ep.habits().refresh() }
        runCatching { ep.database().seenKeys().deleteOlderThan(System.currentTimeMillis() - 120L * 24 * 60 * 60 * 1000) }
        return Result.success()
    }
}
