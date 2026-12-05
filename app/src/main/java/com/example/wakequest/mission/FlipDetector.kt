package com.example.wakequest.mission

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener

/** 화면이 아래를 향하고(가속도 z < -8) 있을 때를 "엎어 둔 상태"로 본다. 상태가 바뀔 때만 알린다. */
class FlipDetector(private val onFlipStateChanged: (isFlipped: Boolean) -> Unit) : SensorEventListener {

    private var isFaceDown = false
    private var lastState = false

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                isFaceDown = it.values[2] < -8.0f
                val flipped = isFaceDown
                if (flipped != lastState) {
                    lastState = flipped
                    onFlipStateChanged(flipped)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this mission
    }

    /** 상태를 초기화한다. */
    fun reset() {
        isFaceDown = false
        lastState = false
    }
}
