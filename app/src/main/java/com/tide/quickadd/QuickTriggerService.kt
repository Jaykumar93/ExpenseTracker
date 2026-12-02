package com.tide.quickadd

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tide.R
import com.tide.capture.CaptureEntryPoint
import com.tide.capture.Permissions
import com.tide.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Keeps the quick-add triggers alive: the floating button and shake detection.
 * Runs as a foreground service (the phone needs the notification to let the sensor and the overlay
 * keep working). It watches the settings and stops itself when both triggers are off.
 */
class QuickTriggerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var bubble: View? = null
    private var shake: ShakeDetector? = null
    private var backTap: BackTapDetector? = null
    private lateinit var sensors: SensorManager
    private lateinit var windows: WindowManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        sensors = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        windows = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNow()
        if (job == null) {
            job = scope.launch {
                CaptureEntryPoint.get(applicationContext).settings().settings.distinctUntilChanged().collect { s ->
                    if (!s.bubbleEnabled && !s.shakeEnabled && !s.backTapEnabled) {
                        stopSelf()
                        return@collect
                    }
                    setBubble(s.bubbleEnabled && Permissions.overlayGranted(this@QuickTriggerService))
                    setShake(s.shakeEnabled, s.shakeSensitivity)
                    setBackTap(s.backTapEnabled, s.backTapSensitivity)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        setBubble(false)
        setShake(false, 1)
        setBackTap(false, 1)
        scope.cancel()
        super.onDestroy()
    }

    private fun startForegroundNow() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Quick add", NotificationManager.IMPORTANCE_MIN).apply {
                description = "Keeps the floating button and shake to add running"
            },
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_tile_wallet)
            .setContentTitle("Quick add is on")
            .setContentText("Open quick add with the floating button, a shake or a back tap")
            .setContentIntent(open)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun setShake(on: Boolean, sensitivity: Int) {
        val current = shake
        if (!on) {
            current?.let { sensors.unregisterListener(it) }
            shake = null
            return
        }
        if (current != null) {
            current.sensitivity = sensitivity
            return
        }
        val accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        val detector = ShakeDetector {
            val power = getSystemService(Context.POWER_SERVICE) as PowerManager
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            // Only when the phone is awake and unlocked, so a bag or pocket never opens it.
            if (power.isInteractive && !keyguard.isKeyguardLocked) QuickAdd.showOverlay(applicationContext)
        }.also { it.sensitivity = sensitivity }
        val registered = runCatching { sensors.registerListener(detector, accel, SensorManager.SENSOR_DELAY_GAME) }.getOrDefault(false)
        if (registered) shake = detector
    }

    private fun setBackTap(on: Boolean, sensitivity: Int) {
        val current = backTap
        if (!on) {
            current?.let { sensors.unregisterListener(it) }
            backTap = null
            return
        }
        if (current != null) {
            current.sensitivity = sensitivity
            return
        }
        val accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        val gyroSensor = sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val detector = BackTapDetector(hasGyroscope = gyroSensor != null) {
            val power = getSystemService(Context.POWER_SERVICE) as PowerManager
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (power.isInteractive && !keyguard.isKeyguardLocked) QuickAdd.showOverlay(applicationContext)
        }.also { it.sensitivity = sensitivity }
        // The fastest rate needs a permission some phones enforce. Fall back to a slower rate rather than crash.
        fun register(sensor: Sensor): Boolean =
            runCatching { sensors.registerListener(detector, sensor, SensorManager.SENSOR_DELAY_FASTEST) }.getOrDefault(false) ||
                runCatching { sensors.registerListener(detector, sensor, SensorManager.SENSOR_DELAY_GAME) }.getOrDefault(false)
        val registered = register(accel)
        if (registered && gyroSensor != null) register(gyroSensor)
        if (registered) backTap = detector
    }

    private fun setBubble(on: Boolean) {
        if (!on) {
            bubble?.let { runCatching { windows.removeView(it) } }
            bubble = null
            return
        }
        if (bubble != null) return
        val size = dp(52)
        val view = TextView(this).apply {
            text = "₹"
            setTextColor(Color.parseColor("#0F2A27"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            gravity = Gravity.CENTER
            contentDescription = "Add expense"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#6CC5B6"))
                setStroke(dp(1), Color.parseColor("#33000000"))
            }
            elevation = dp(6).toFloat()
        }
        val lp = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(8)
            y = resources.displayMetrics.heightPixels / 3
        }
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = lp.x; startY = lp.y; moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) moved = true
                    if (moved) {
                        lp.x = (startX + dx).toInt().coerceAtLeast(0)
                        lp.y = (startY + dy).toInt().coerceAtLeast(0)
                        runCatching { windows.updateViewLayout(v, lp) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        v.performClick()
                        QuickAdd.showOverlay(applicationContext)
                    }
                    true
                }
                else -> false
            }
        }
        runCatching { windows.addView(view, lp) }.onSuccess { bubble = view }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val CHANNEL = "quick_triggers"
        private const val NOTIF_ID = 4101

        /** Starts the service. It stops itself again if both triggers are off. Call from the foreground or at boot. */
        fun start(context: Context) {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, QuickTriggerService::class.java)) }
        }
    }
}
