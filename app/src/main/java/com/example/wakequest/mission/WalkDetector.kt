package com.example.wakequest.mission

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener

class WalkDetector(private val onStepCountChanged: (Int) -> Unit) : SensorEventListener {

    private var initialStepCount = -1f
    private var currentSessionSteps = 0

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalStepsSinceReboot = it.values[0]

                // Record the first step count when the listener is registered
                if (initialStepCount < 0) {
                    initialStepCount = totalStepsSinceReboot
                }

                // Calculate steps taken during this active session
                currentSessionSteps = (totalStepsSinceReboot - initialStepCount).toInt()
                onStepCountChanged(currentSessionSteps)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this mission
    }
}