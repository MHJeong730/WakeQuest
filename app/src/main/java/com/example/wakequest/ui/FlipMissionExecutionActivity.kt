package com.example.wakequest.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityFlipMissionExecutionBinding
import com.example.wakequest.mission.FlipDetector
import com.example.wakequest.mission.MissionHost
import com.example.wakequest.mission.MissionType

class FlipMissionExecutionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFlipMissionExecutionBinding
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var proximity: Sensor? = null
    private lateinit var flipDetector: FlipDetector

    private var holdSeconds = MissionType.FLIP.defaultTarget
    private var flippedSince = 0L
    private var completed = false
    private val handler = Handler(Looper.getMainLooper())

    private val holdTick = object : Runnable {
        override fun run() {
            if (completed || flippedSince == 0L) return
            val elapsed = SystemClock.elapsedRealtime() - flippedSince
            if (elapsed >= holdSeconds * 1000L) {
                completed = true
                MissionHost.complete(this@FlipMissionExecutionActivity, MissionType.FLIP)
                return
            }
            val remaining = (holdSeconds - (elapsed / 1000).toInt()).coerceAtLeast(1)
            binding.textInstructionDesc.text = getString(R.string.flip_hold_remaining, remaining)
            handler.postDelayed(this, 200L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityFlipMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        holdSeconds = MissionHost.target(this, MissionType.FLIP)
        showInstruction()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        flipDetector = FlipDetector { flipped -> onFlipStateChanged(flipped) }
    }

    private fun onFlipStateChanged(flipped: Boolean) {
        if (completed) return
        if (flipped) {
            flippedSince = SystemClock.elapsedRealtime()
            handler.removeCallbacks(holdTick)
            handler.post(holdTick)
        } else {
            flippedSince = 0L
            handler.removeCallbacks(holdTick)
            showInstruction()
        }
    }

    private fun showInstruction() {
        binding.textInstructionDesc.text = getString(R.string.flip_instruction, holdSeconds)
    }

    override fun onResume() {
        super.onResume()
        flipDetector.reset()
        accelerometer?.let { sensorManager.registerListener(flipDetector, it, SensorManager.SENSOR_DELAY_UI) }
        proximity?.let { sensorManager.registerListener(flipDetector, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(flipDetector)
        handler.removeCallbacks(holdTick)
        flippedSince = 0L
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean =
        MissionHost.consumeVolumeKey(this, keyCode) || super.onKeyDown(keyCode, event)
}
