package com.tide.capture

import android.content.Context
import android.provider.Telephony
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the SMS inbox to find payments that arrived while the app was not running
 * (for example because the phone's battery saver stopped it). Safe to run any number of times:
 * messages already handled are recognised and skipped.
 */
@Singleton
class InboxScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val orchestrator: CaptureOrchestrator,
    private val settings: com.tide.domain.repo.SettingsRepository,
) {
    /** Returns how many new or paired payments were found. Old payments are saved quietly, with no pop-up. */
    suspend fun scan(sinceMillis: Long = System.currentTimeMillis() - THIRTY_DAYS_MS): Int = withContext(Dispatchers.IO) {
        if (!Permissions.smsGranted(context)) return@withContext 0
        // Tracking starts at midnight on the first day the app scanned. Older messages are never imported.
        var trackFrom = settings.settings.first().trackFromMillis
        if (trackFrom == 0L) {
            trackFrom = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            settings.update { it.copy(trackFromMillis = trackFrom) }
        }
        val since = maxOf(sinceMillis, trackFrom)
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        val found = ArrayList<Row>()
        try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI, projection, "${Telephony.Sms.DATE} >= ?",
                arrayOf(since.toString()), "${Telephony.Sms.DATE} ASC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(Telephony.Sms._ID)
                val addrCol = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyCol = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateCol = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
                while (c.moveToNext()) {
                    val address = c.getString(addrCol).orEmpty()
                    val body = c.getString(bodyCol).orEmpty()
                    if (address.isNotEmpty() && body.isNotEmpty()) {
                        found += Row(c.getLong(idCol), address, body, c.getLong(dateCol))
                    }
                }
            }
        } catch (_: SecurityException) {
            return@withContext 0
        }
        var count = 0
        for (r in found) {
            val outcome = runCatching { orchestrator.handleSmsDetailed(r.sender, r.body, r.date, r.id, quiet = true) }.getOrNull()
            if (outcome?.txnId != null) count++
        }
        count
    }

    private class Row(val id: Long, val sender: String, val body: String, val date: Long)

    private companion object {
        const val THIRTY_DAYS_MS = 30L * 24 * 60 * 60 * 1000
    }
}
