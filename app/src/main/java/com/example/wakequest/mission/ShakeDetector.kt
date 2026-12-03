package com.example.wakequest.mission

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/** 가속도(중력 배수)가 임계값을 넘으면 한 번 흔든 것으로 센다. 임계값이 낮을수록 민감하다. */
class ShakeDetector(
    private val shakeThresholdGravity: Float = THRESHOLD_MEDIUM,
    private val onShake: () -> Unit
) : SensorEventListener {

    // Minimum time between recognized shakes (in milliseconds).
    private val shakeSlopTimeMs = 300
    private var lastShakeTime: Long = 0

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            val x = it.values[0] / SensorManager.GRAVITY_EARTH
            val y = it.values[1] / SensorManager.GRAVITY_EARTH
            val z = it.values[2] / SensorManager.GRAVITY_EARTH

            val gForce = sqrt((x * x + y * y + z * z).toDouble()).toFloat()

            if (gForce > shakeThresholdGravity) {
                val now = System.currentTimeMillis()
                if (lastShakeTime + shakeSlopTimeMs > now) return
                lastShakeTime = now
                onShake()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this mission
    }

    companion object {
        const val THRESHOLD_LOW_SENSITIVITY = 2.3f   // 세게 흔들어야 셈
        const val THRESHOLD_MEDIUM = 1.8f            // 기존 값
        const val THRESHOLD_HIGH_SENSITIVITY = 1.4f  // 가볍게 흔들어도 셈

        fun thresholdFor(level: Int): Float = when (level) {
            0 -> THRESHOLD_LOW_SENSITIVITY
            2 -> THRESHOLD_HIGH_SENSITIVITY
            else -> THRESHOLD_MEDIUM
        }
    }
}
