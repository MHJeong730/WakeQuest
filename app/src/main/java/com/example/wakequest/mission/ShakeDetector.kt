package com.example.wakequest.mission

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class ShakeDetector(private val onShake: () -> Unit) : SensorEventListener {

    // Gravity threshold for shake detection. 
    // Reduced from 2.7f to 1.8f for a more natural physical phone shake experience.
    // 1.0f is rest (gravity). 1.8f means a moderate, deliberate shake.
    private var shakeThresholdGravity = 1.8f
    // Minimum time between recognized shakes (in milliseconds). 
    // Reduced to 300ms to allow a faster shaking rhythm.
    private var shakeSlopTimeMs = 300
    private var lastShakeTime: Long = 0

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            val x = it.values[0] / SensorManager.GRAVITY_EARTH
            val y = it.values[1] / SensorManager.GRAVITY_EARTH
            val z = it.values[2] / SensorManager.GRAVITY_EARTH

            val gForce = sqrt((x * x + y * y + z * z).toDouble()).toFloat()

            if (gForce > shakeThresholdGravity) {
                val now = System.currentTimeMillis()

                // Ignore shake events that happen too close to each other
                if (lastShakeTime + shakeSlopTimeMs > now) {
                    return
                }

                lastShakeTime = now
                onShake()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this mission
    }
}