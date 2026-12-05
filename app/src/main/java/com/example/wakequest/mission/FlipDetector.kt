package com.example.wakequest.mission

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener

/** 화면이 아래를 향하고(가속도 z < -8) 근접 센서가 가려졌을 때를 "엎어 둔 상태"로 본다. 상태가 바뀔 때만 알린다. */
class FlipDetector(private val onFlipStateChanged: (isFlipped: Boolean) -> Unit) : SensorEventListener {

    private var isFaceDown = false
    private var isCovered = false
    private var lastState = false

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> isFaceDown = it.values[2] < -8.0f
                Sensor.TYPE_PROXIMITY -> {
                    val distance = it.values[0]
                    isCovered = distance < it.sensor.maximumRange && distance < 3.0f
                }
            }
            val flipped = isFaceDown && isCovered
            if (flipped != lastState) {
                lastState = flipped
                onFlipStateChanged(flipped)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this mission
    }

    /** 화면이 다시 보일 때 처음 상태로 (그래야 계속 엎어 둔 상태여도 다시 알림이 온다). */
    fun reset() {
        isFaceDown = false
        isCovered = false
        lastState = false
    }
}
