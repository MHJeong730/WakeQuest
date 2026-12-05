package com.example.wakequest.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityShakeMissionExecutionBinding
import com.example.wakequest.mission.MissionHost
import com.example.wakequest.mission.MissionType
import com.example.wakequest.mission.ShakeDetector

class ShakeMissionExecutionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShakeMissionExecutionBinding
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private lateinit var shakeDetector: ShakeDetector

    private var targetShakes = MissionType.SHAKE.defaultTarget
    private var currentShakes = 0
    private var completed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityShakeMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        targetShakes = MissionHost.target(this, MissionType.SHAKE)
        currentShakes = savedInstanceState?.getInt(KEY_COUNT) ?: 0
        binding.textInstruction.text = getString(R.string.shake_instruction, targetShakes)
        updateUI()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        shakeDetector = ShakeDetector(ShakeDetector.thresholdFor(MissionHost.level(this))) {
            onShakeDetected()
        }
    }

    private fun onShakeDetected() {
        if (completed) return
        currentShakes++
        updateUI()
        if (currentShakes >= targetShakes) {
            completed = true
            MissionHost.complete(this, MissionType.SHAKE)
        }
    }

    private fun updateUI() {
        val shown = currentShakes.coerceAtMost(targetShakes)
        binding.textShakeCount.text = getString(R.string.progress_fraction, shown, targetShakes)
        binding.progressShake.progress = shown * 100 / targetShakes
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_COUNT, currentShakes)
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(shakeDetector, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(shakeDetector)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean =
        MissionHost.consumeVolumeKey(this, keyCode) || super.onKeyDown(keyCode, event)

    companion object {
        private const val KEY_COUNT = "shake_count"
    }
}
