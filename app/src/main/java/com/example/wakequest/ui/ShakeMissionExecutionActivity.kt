package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityShakeMissionExecutionBinding
import com.example.wakequest.mission.ShakeDetector

class ShakeMissionExecutionActivity : AppCompatActivity() {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private lateinit var shakeDetector: ShakeDetector

    private val targetShakes = 10
    private var currentShakes = 0

    private lateinit var binding: ActivityShakeMissionExecutionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityShakeMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize progress
        updateUI()

        // Setup Sensors
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        shakeDetector = ShakeDetector {
            onShakeDetected()
        }
    }

    private fun onShakeDetected() {
        if (currentShakes < targetShakes) {
            currentShakes++
            updateUI()

            if (currentShakes >= targetShakes) {
                onMissionComplete()
            }
        }
    }

    private fun updateUI() {
        binding.textShakeCount.text = "$currentShakes / $targetShakes"
        binding.progressShake.progress = (currentShakes.toFloat() / targetShakes * 100).toInt()
    }

    private fun onMissionComplete() {
        // Mission accomplished! Proceed to success screen
        val intent = Intent(this, SuccessActivity::class.java)
        startActivity(intent)
        finish() // Close this activity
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
}