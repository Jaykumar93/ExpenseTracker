package com.tide.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.tide.capture.CaptureEvent
import com.tide.ui.capture.AutoSavedPill
import com.tide.ui.capture.CaptureCardContent
import com.tide.ui.design.TideTheme

/**
 * Draws the capture card and the auto-saved pill in a system overlay window.
 * All functions must be called on the main thread. They return false if the window could not be
 * added (permission revoked, window manager refused), so the caller can fall back to a notification.
 */
object OverlayController {
    private const val CARD_TIMEOUT_MS = 20_000L
    private const val PILL_TIMEOUT_MS = 6_000L

    private val handler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var timeout: Runnable? = null

    /** Capture card at the bottom. Takes focus so the note field can use the keyboard. */
    fun showCard(context: Context, event: CaptureEvent, onSave: (String, String) -> Unit, onLater: () -> Unit): Boolean =
        show(context, atBottom = true, focusable = true, timeoutMs = CARD_TIMEOUT_MS) { close ->
            CaptureCardContent(
                event = event,
                onSave = { category, note -> onSave(category, note); close() },
                onLater = { onLater(); close() },
            )
        }

    /** Pill at the top for confident, auto-saved payments. Never takes focus. */
    fun showPill(context: Context, event: CaptureEvent, onUndo: () -> Unit): Boolean =
        show(context, atBottom = false, focusable = false, timeoutMs = PILL_TIMEOUT_MS) { close ->
            AutoSavedPill(event = event, onUndo = { onUndo(); close() })
        }

    fun dismiss() {
        timeout?.let { handler.removeCallbacks(it) }
        timeout = null
        val v = view
        val ctx = appContext
        if (v != null && ctx != null) {
            runCatching { (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) }
        }
        owner?.destroy()
        view = null
        owner = null
    }

    private fun show(
        context: Context,
        atBottom: Boolean,
        focusable: Boolean,
        timeoutMs: Long,
        content: @Composable (close: () -> Unit) -> Unit,
    ): Boolean {
        check(Looper.myLooper() == Looper.getMainLooper()) { "OverlayController must be used on the main thread" }
        val app = context.applicationContext
        appContext = app
        dismiss()

        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val newOwner = OverlayOwner()
        val cv = ComposeView(app)
        cv.setViewTreeLifecycleOwner(newOwner)
        cv.setViewTreeViewModelStoreOwner(newOwner)
        cv.setViewTreeSavedStateRegistryOwner(newOwner)
        cv.setContent {
            TideTheme {
                Box(Modifier.fillMaxWidth().padding(12.dp)) { content { dismiss() } }
            }
        }

        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        if (!focusable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = (if (atBottom) Gravity.BOTTOM else Gravity.TOP) or Gravity.CENTER_HORIZONTAL
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        return try {
            newOwner.start()
            wm.addView(cv, lp)
            view = cv
            owner = newOwner
            val r = Runnable { dismiss() }
            timeout = r
            handler.postDelayed(r, timeoutMs)
            true
        } catch (e: Exception) {
            // BadTokenException, SecurityException or similar: the caller shows a notification instead.
            newOwner.destroy()
            false
        }
    }
}

/** Gives the ComposeView in the overlay the lifecycle, saved-state and ViewModel owners it needs outside an Activity. */
internal class OverlayOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    init {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
    }

    fun start() {
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
        store.clear()
    }
}
