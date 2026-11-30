package com.tide.quickadd

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.sqrt

/**
 * Counts hard jolts on the accelerometer. Three jolts inside about one second count as a shake.
 * [sensitivity]: 0 light (easy), 1 medium, 2 hard.
 */
class ShakeDetector(private val onShake: () -> Unit) : SensorEventListener {
    var sensitivity: Int = 1

    private var count = 0
    private var firstJoltAt = 0L
    private var lastJoltAt = 0L
    private var lastFiredAt = 0L

    private fun thresholdG(): Float = when (sensitivity) {
        0 -> 1.7f
        2 -> 2.6f
        else -> 2.1f
    }

    override fun onSensorChanged(event: SensorEvent) {
        val g = sqrt(event.values[0] * event.values[0] + event.values[1] * event.values[1] + event.values[2] * event.values[2]) /
            SensorManager.GRAVITY_EARTH
        if (g < thresholdG()) return
        Log.d("ShakeDetector", "jolt g=${"%.2f".format(g)} count=$count")
        val now = event.timestamp / 1_000_000L
        if (now - lastFiredAt < COOLDOWN_MS) return
        if (now - lastJoltAt < MIN_GAP_MS) return
        if (count == 0 || now - firstJoltAt > WINDOW_MS) {
            count = 0
            firstJoltAt = now
        }
        count++
        lastJoltAt = now
        if (count >= JOLTS) {
            count = 0
            lastFiredAt = now
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val JOLTS = 3
        const val WINDOW_MS = 1_500L
        const val MIN_GAP_MS = 80L
        const val COOLDOWN_MS = 2_500L
    }
}
