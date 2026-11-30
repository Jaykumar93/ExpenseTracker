package com.tide.quickadd

import com.tide.domain.model.SpreadChoice
import com.tide.domain.model.Split
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build
import android.widget.Toast
import com.tide.capture.CaptureEntryPoint
import com.tide.capture.Permissions
import com.tide.domain.model.Money
import com.tide.domain.model.NewExpense
import com.tide.domain.model.PayMode
import com.tide.overlay.OverlayController
import com.tide.ui.QuickAddActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The one way every trigger (tile, bubble, shake, shortcut) opens manual entry and saves it. */
object QuickAdd {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val main = Handler(Looper.getMainLooper())

    /** Saves a cash expense. Quick add has no merchant, so the category is the label. */
    fun save(context: Context, rupees: Long, category: String, note: String = "", people: Int = 1, spread: SpreadChoice = SpreadChoice.NONE) {
        val app = context.applicationContext
        scope.launch {
            val ok = runCatching {
                val repo = CaptureEntryPoint.get(app).transactions()
                val paise = Money.paise(rupees)
                val id = repo.addManual(
                    NewExpense(
                        amountPaise = paise,
                        category = category,
                        merchant = note.trim().ifBlank { "Cash expense" },
                        note = note.trim(),
                        payMode = PayMode.CASH,
                        occurredAt = System.currentTimeMillis(),
                    ),
                )
                Split.equalShare(paise, people)?.let { share -> repo.setSplit(id, share, false) }
                spread.resolve(System.currentTimeMillis())?.let { (start, days) -> repo.setSpread(id, start, days) }
            }.isSuccess
            main.post {
                Toast.makeText(app, if (ok) "Saved ${Money.format(Money.paise(rupees))} to $category" else "Couldn't save. Try again.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Shows the card over whatever app is open. Needs "display over other apps". Without it, falls back
     * to the translucent QuickAddActivity, which the system may refuse when started from the background.
     */
    fun showOverlay(context: Context) {
        val app = context.applicationContext
        main.post {
            val shown = Permissions.overlayGranted(app) &&
                runCatching { OverlayController.showQuickAdd(app) { rupees, category, note, people, spread -> save(app, rupees, category, note, people, spread) } }.getOrDefault(false)
            if (shown) haptic(app) else openActivity(app)
        }
    }

    /**
     * A firm buzz so you feel the card open. A plain "click" effect is scaled down by the phone's touch
     * feedback setting and can feel faint, so this uses a 60 ms full-strength pulse tagged as a notification.
     */
    fun haptic(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createOneShot(60L, 255)
            } else {
                VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                vibrator.vibrate(effect, android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_NOTIFICATION))
            } else {
                vibrator.vibrate(effect)
            }
        }
    }

    fun openActivity(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, QuickAddActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            )
        }
    }
}
