package com.tide.quickadd

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.util.Log
import kotlin.math.abs

/**
 * Detects a double tap on the upper half or the centre of the back of the phone.
 *
 * Two sensors work together:
 * - The accelerometer sees the tap itself: a short, sharp jolt along z (out of the screen) with little
 *   sideways movement.
 * - The gyroscope says where the tap landed. A tap near the top edge pushes the top of the phone toward
 *   you, so the phone briefly rotates about its x axis with a positive sign. A tap in the middle barely
 *   rotates it, and a tap near the bottom rotates it the other way. Taps near the left or right edge turn
 *   it about y, which is ignored here.
 *
 * Measured on a real phone (Motorola Edge 50 Neo, held in one hand): bottom taps rotate the phone the opposite
 * way (about -1.0 to -1.9 rad/s) and are rejected. Top and middle taps cannot be told apart, so both are accepted
 * and only the bottom is refused. A first tap is also ignored while the phone is being
 * moved about (large rotation just before it), which is what walking or handling looks like.
 *
 * Two such taps 150 to 500 ms apart count. This is a heuristic, so it is labelled experimental. Without a
 * gyroscope it cannot tell where the tap was, so it accepts a tap anywhere but with a harder threshold.
 * [sensitivity]: 0 light (easy), 1 medium, 2 hard.
 */
class BackTapDetector(private val hasGyroscope: Boolean, private val onDoubleTap: () -> Unit) : SensorEventListener {
    var sensitivity: Int = 1

    private class Gyro(val timeMs: Long, val x: Float, val y: Float, val z: Float)

    private val gyro = ArrayDeque<Gyro>()

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var haveLast = false
    private var firstTapAt = 0L
    private var lastSpikeAt = 0L
    private var lastFiredAt = 0L

    /** A tap that was seen by the accelerometer and is waiting for the gyroscope window to close. */
    private var pendingAt = 0L

    /** Minimum z jerk between two samples, in m/s squared. Higher than before: it was too easy to set off. */
    private fun threshold(): Float {
        val base = when (sensitivity) {
            0 -> 4.5f
            2 -> 8.5f
            else -> 6.0f
        }
        return if (hasGyroscope) base else base + 2f
    }

    /** A tap that turns the phone this far the "bottom" way (rad/s, about x) landed low on the back and is ignored. */
    private fun bottomSpin(): Float = when (sensitivity) {
        0 -> 0.9f
        2 -> 0.45f
        else -> 0.6f
    }

    override fun onSensorChanged(event: SensorEvent) {
        val now = event.timestamp / 1_000_000L
        if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
            gyro.addLast(Gyro(now, event.values[0], event.values[1], event.values[2]))
            while (gyro.isNotEmpty() && now - gyro.first().timeMs > KEEP_MS) gyro.removeFirst()
            resolve(now)
            return
        }

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        if (!haveLast) {
            lastX = x; lastY = y; lastZ = z; haveLast = true
            return
        }
        val dz = abs(z - lastZ)
        val sideways = abs(x - lastX) + abs(y - lastY)
        lastX = x; lastY = y; lastZ = z
        resolve(now)

        // A back tap is mostly z. Large sideways change means the phone is being moved or shaken.
        if (dz < threshold() || sideways > dz * 0.7f) return

        if (now - lastFiredAt < COOLDOWN_MS) return
        // One tap rings for several samples. Count it once.
        if (now - lastSpikeAt < RING_MS) {
            lastSpikeAt = now
            return
        }
        lastSpikeAt = now
        Log.d(TAG, "spike dz=${"%.1f".format(dz)} side=${"%.1f".format(sideways)}")

        if (hasGyroscope) {
            pendingAt = now // decided once the gyroscope samples around it have arrived
        } else {
            countTap(now)
        }
    }

    /** Looks at the gyroscope readings around a pending tap and counts it only if it landed on the top third. */
    private fun resolve(now: Long) {
        val at = pendingAt
        if (at == 0L || now - at < WINDOW_MS) return
        pendingAt = 0L
        var peakX = 0f
        var peakY = 0f
        for (g in gyro) {
            if (g.timeMs < at - WINDOW_MS || g.timeMs > at + WINDOW_MS) continue
            if (abs(g.x) > abs(peakX)) peakX = g.x
            if (abs(g.y) > abs(peakY)) peakY = g.y
        }
        val upper = peakX > -bottomSpin()

        // A first tap right after big rotation means the phone is being carried or turned, not tapped.
        val isFirst = firstTapAt == 0L || at - firstTapAt > MAX_GAP_MS
        var busy = 0f
        if (isFirst) {
            for (g in gyro) {
                if (g.timeMs < at - BUSY_BEFORE_MS || g.timeMs > at - WINDOW_MS) continue
                busy = maxOf(busy, abs(g.x), abs(g.y), abs(g.z))
            }
        }
        val moving = busy > BUSY_LIMIT
        Log.d(TAG, "tap spinX=${"%.2f".format(peakX)} spinY=${"%.2f".format(peakY)} busy=${"%.1f".format(busy)} upper=$upper moving=$moving")
        if (upper && !moving) countTap(at)
    }

    private fun countTap(at: Long) {
        val gap = at - firstTapAt
        if (firstTapAt != 0L && gap in MIN_GAP_MS..MAX_GAP_MS) {
            firstTapAt = 0L
            lastFiredAt = at
            onDoubleTap()
        } else {
            firstTapAt = at
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val TAG = "BackTapDetector"
        const val RING_MS = 90L
        const val WINDOW_MS = 40L
        const val KEEP_MS = 450L
        const val BUSY_BEFORE_MS = 350L
        const val BUSY_LIMIT = 3.0f
        const val MIN_GAP_MS = 150L
        const val MAX_GAP_MS = 500L
        const val COOLDOWN_MS = 2_000L
    }
}
