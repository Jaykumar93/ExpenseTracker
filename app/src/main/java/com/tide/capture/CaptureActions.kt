package com.tide.capture

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** What Settings can ask the capture code to do. */
@Singleton
class CaptureActions @Inject constructor(
    private val orchestrator: CaptureOrchestrator,
    private val scanner: InboxScanner,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Rescan the inbox. Returns how many payments were found. */
    suspend fun rescan(): Int = scanner.scan()

    /**
     * Sends a fake HDFC debit (Swiggy, 142 rupees) through the real pipeline, so the pop-up,
     * saving and learning can be tried without waiting for a real payment.
     */
    fun fireTestPayment() {
        val now = System.currentTimeMillis()
        val date = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH).format(Date(now))
        val ref = (now % 1_000_000_000_000L).toString().padStart(12, '0')
        val body = "HDFC Bank: Rs.142.00 debited from a/c XX4821 on $date to SWIGGY*8812 via UPI. Ref $ref"
        scope.launch { runCatching { orchestrator.handleSms("VM-HDFCBK", body, now, null) } }
    }
}
