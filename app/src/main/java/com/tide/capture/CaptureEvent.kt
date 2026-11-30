package com.tide.capture

import com.tide.domain.model.Source
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Emitted after a captured payment has been saved. The overlay (or the notification fallback)
 * listens and shows the capture card or the auto-saved pill.
 */
data class CaptureEvent(
    val txnId: Long,
    val merchant: String,
    val amountPaise: Long,
    val source: Source,
    val suggestedCategory: String?,
    val confidence: Int,
    val reason: String?,
    /** True when confidence passed the user's threshold and the payment was saved without asking. */
    val autoSaved: Boolean,
    val receivedAt: Long,
    /** For example "HDFC · 1:14 pm". */
    val sourceLabel: String,
)

/** Process-wide bus for capture events. */
object CaptureEvents {
    private val _flow = MutableSharedFlow<CaptureEvent>(extraBufferCapacity = 16)
    val flow: SharedFlow<CaptureEvent> = _flow.asSharedFlow()
    fun emit(event: CaptureEvent) { _flow.tryEmit(event) }
}
