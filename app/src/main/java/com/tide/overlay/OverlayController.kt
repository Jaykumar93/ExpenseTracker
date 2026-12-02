package com.tide.overlay

import com.tide.ui.design.cardTransition
import com.tide.domain.model.SpreadChoice
import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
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
import com.tide.ui.capture.QuickAddCard
import com.tide.ui.design.TideTheme

/**
 * Draws the capture card and the auto-saved pill in a system overlay window.
 * All functions must be called on the main thread. They return false if the window could not be
 * added (permission revoked, window manager refused), so the caller can fall back to a notification.
 */
object OverlayController {
    // Cards stay until you close them. Only the small auto-saved pill (which has an Undo) hides itself.
    private const val PILL_TIMEOUT_MS = 6_000L

    private val handler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var view: View? = null
    private var owner: OverlayOwner? = null
    private var timeout: Runnable? = null
    private var params: WindowManager.LayoutParams? = null

    /** A tap outside closes the quick-add card only while nothing is typed, so a stray tap never throws away an entry. */
    @Volatile private var outsideCloseAllowed = true

    /** True while the card plays its close animation, just before the window is removed. */
    private val closing = androidx.compose.runtime.mutableStateOf(false)
    private var closeJob: Runnable? = null

    /** Capture card at the bottom. Takes focus so the note field can use the keyboard. */
    fun showCard(context: Context, event: CaptureEvent, onSave: (String, String, Int, SpreadChoice) -> Unit, onLater: () -> Unit): Boolean =
        show(context, atBottom = true, focusable = true, timeoutMs = null) { close ->
            CaptureCardContent(
                event = event,
                onSave = { category, note, people, spread -> onSave(category, note, people, spread); close() },
                onLater = { onLater(); close() },
            )
        }

    /** Manual quick-add card at the bottom. No text field, so the window never needs focus or the keyboard. */
    fun showQuickAdd(context: Context, onSave: (Long, String, String, Int, SpreadChoice) -> Unit): Boolean =
        show(context, atBottom = true, focusable = true, timeoutMs = null, dismissable = true) { close ->
            QuickAddCard(
                onSave = { rupees, category, note, people, spread -> onSave(rupees, category, note, people, spread); close() },
                onClose = close,
                onNoteOpened = { makeFocusable() },
                onDirty = { dirty -> outsideCloseAllowed = !dirty },
            )
        }

    /** The overlay starts non-focusable so it never steals the keyboard. Opening the note field needs focus. */
    private fun makeFocusable() {
        val v = view ?: return
        val lp = params ?: return
        val ctx = appContext ?: return
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        runCatching { (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).updateViewLayout(v, lp) }
    }

    /** Pill at the top for confident, auto-saved payments. Never takes focus. */
    fun showPill(context: Context, event: CaptureEvent, onUndo: () -> Unit): Boolean =
        show(context, atBottom = false, focusable = false, timeoutMs = PILL_TIMEOUT_MS, animated = false) { close ->
            AutoSavedPill(event = event, onUndo = { onUndo(); close() })
        }

    /** Closes with the exit animation, then removes the window. Safe to call twice. */
    fun requestClose() {
        if (view == null) return
        if (closing.value) return
        closing.value = true
        val r = Runnable { dismiss() }
        closeJob = r
        handler.postDelayed(r, com.tide.ui.design.TideMotion.CloseMs.toLong() + 20L)
    }

    fun dismiss() {
        timeout?.let { handler.removeCallbacks(it) }
        timeout = null
        closeJob?.let { handler.removeCallbacks(it) }
        closeJob = null
        closing.value = false
        val v = view
        val ctx = appContext
        if (v != null && ctx != null) {
            runCatching { (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) }
        }
        owner?.destroy()
        view = null
        owner = null
        params = null
    }

    private fun show(
        context: Context,
        atBottom: Boolean,
        focusable: Boolean,
        timeoutMs: Long?,
        dismissable: Boolean = false,
        animated: Boolean = true,
        content: @Composable (close: () -> Unit) -> Unit,
    ): Boolean {
        check(Looper.myLooper() == Looper.getMainLooper()) { "OverlayController must be used on the main thread" }
        val app = context.applicationContext
        appContext = app
        dismiss()
        outsideCloseAllowed = true
        closing.value = false

        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val newOwner = OverlayOwner()
        val cv = ComposeView(app)
        cv.setViewTreeLifecycleOwner(newOwner)
        cv.setViewTreeViewModelStoreOwner(newOwner)
        cv.setViewTreeSavedStateRegistryOwner(newOwner)
        // With [dismissable], the card sits inside a frame that closes it on Back or on a tap outside it.
        val root: View = if (dismissable) {
            DismissFrame(app, canCloseOnOutsideTap = { outsideCloseAllowed }) { requestClose() }.also {
                it.setViewTreeLifecycleOwner(newOwner)
                it.setViewTreeViewModelStoreOwner(newOwner)
                it.setViewTreeSavedStateRegistryOwner(newOwner)
                it.addView(cv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            }
        } else {
            cv
        }
        cv.setContent {
            TideTheme {
                // Cards (not the small pill) rise in with a spring and drop away when closed.
                val motion = if (animated) Modifier.cardTransition(closing.value) else Modifier
                Box(Modifier.fillMaxWidth().padding(12.dp).then(motion)) { content { if (animated) requestClose() else dismiss() } }
            }
        }

        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        if (!focusable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (dismissable) flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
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
            wm.addView(root, lp)
            view = root
            owner = newOwner
            params = lp
            if (timeoutMs != null) {
                val r = Runnable { dismiss() }
                timeout = r
                handler.postDelayed(r, timeoutMs)
            }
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

/**
 * Root of a dismissable overlay. Back closes it, and so does a tap outside it (delivered as ACTION_OUTSIDE
 * because the window watches outside touches). Taps outside still reach the app underneath.
 */
internal class DismissFrame(
    context: Context,
    private val canCloseOnOutsideTap: () -> Boolean,
    private val onDismiss: () -> Unit,
) : FrameLayout(context) {
    private fun keyboardShown(): Boolean =
        androidx.core.view.ViewCompat.getRootWindowInsets(this)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == true

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) {
                if (keyboardShown()) {
                    // First Back only puts the keyboard away, so typing never closes the card by accident.
                    clearFocus()
                    (context.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
                        .hideSoftInputFromWindow(windowToken, 0)
                } else {
                    onDismiss()
                }
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_OUTSIDE) {
            // Taps on the keyboard also count as "outside", so they are ignored while it is up.
            if (canCloseOnOutsideTap() && !keyboardShown()) onDismiss()
            return true
        }
        return super.onTouchEvent(event)
    }
}
