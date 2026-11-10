package com.example.wakequest.mission

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener

class LightDetector(private val onLuxChanged: (Float) -> Unit) : SensorEventListener {

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_LIGHT) {
                val lux = it.values[0]
                onLuxChanged(lux)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for light detection
    }
}
