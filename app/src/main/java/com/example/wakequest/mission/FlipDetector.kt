package com.example.wakequest.mission

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener

class FlipDetector(private val onFlipped: () -> Unit) : SensorEventListener {

    private var isFaceDown = false
    private var isCovered = false

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    val z = it.values[2]
                    // Z-axis value approaches -9.8 (Gravity) when the screen faces exactly down.
                    // We allow a margin (e.g., < -8.0f) so it doesn't have to be perfectly flat.
                    isFaceDown = z < -8.0f
                }
                Sensor.TYPE_PROXIMITY -> {
                    // Proximity sensor returns distance in cm. Value < maximum range usually means covered.
                    val distance = it.values[0]
                    isCovered = distance < it.sensor.maximumRange && distance < 3.0f
                }
            }

            // Both conditions must be met: phone is facing down AND proximity is triggered (on table)
            if (isFaceDown && isCovered) {
                onFlipped()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this mission
    }
}