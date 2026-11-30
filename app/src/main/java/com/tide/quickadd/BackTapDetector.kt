package com.tide.quickadd

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.util.Log
import kotlin.math.abs

/**
 * Detects a double tap on the back of the phone from the accelerometer.
 *
 * A tap on the back is a short, sharp jolt along the axis that points out of the screen (z), with
 * little movement sideways. Two such jolts 120 to 600 ms apart count as a double tap. This is a
 * heuristic: knocks on a table or a drop can look the same, so it is labelled experimental.
 * [sensitivity]: 0 light (easy), 1 medium, 2 hard.
 */
class BackTapDetector(private val onDoubleTap: () -> Unit) : SensorEventListener {
    var sensitivity: Int = 1

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var haveLast = false
    private var firstTapAt = 0L
    private var lastSpikeAt = 0L
    private var lastFiredAt = 0L

    /** Minimum z jerk between two samples, in m/s squared. */
    private fun threshold(): Float = when (sensitivity) {
        0 -> 3.0f
        2 -> 6.5f
        else -> 4.5f
    }

    override fun onSensorChanged(event: SensorEvent) {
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

        // A back tap is mostly z. Large sideways change means the phone is being moved or shaken.
        if (dz < threshold() || sideways > dz * 0.9f) return

        val now = event.timestamp / 1_000_000L
        if (now - lastFiredAt < COOLDOWN_MS) return
        // One tap rings for several samples. Count it once.
        if (now - lastSpikeAt < RING_MS) {
            lastSpikeAt = now
            return
        }
        lastSpikeAt = now
        Log.d("BackTapDetector", "spike dz=${"%.1f".format(dz)} side=${"%.1f".format(sideways)}")

        val gap = now - firstTapAt
        if (firstTapAt != 0L && gap in MIN_GAP_MS..MAX_GAP_MS) {
            firstTapAt = 0L
            lastFiredAt = now
            onDoubleTap()
        } else {
            firstTapAt = now
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val RING_MS = 90L
        const val MIN_GAP_MS = 120L
        const val MAX_GAP_MS = 600L
        const val COOLDOWN_MS = 1_500L
    }
}
