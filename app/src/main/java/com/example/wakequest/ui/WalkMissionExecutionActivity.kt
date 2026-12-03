package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityWalkMissionExecutionBinding
import com.example.wakequest.mission.WalkDetector

class WalkMissionExecutionActivity : AppCompatActivity() {

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var walkDetector: WalkDetector

    private val targetSteps = 50
    private var currentSteps = 0

    private lateinit var binding: ActivityWalkMissionExecutionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityWalkMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateUI()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        walkDetector = WalkDetector { steps ->
            onStepDetected(steps)
        }
    }

    private fun onStepDetected(steps: Int) {
        currentSteps = steps
        updateUI()

        if (currentSteps >= targetSteps) {
            onMissionComplete()
        }
    }

    private fun updateUI() {
        // Ensure we don't display more than the target
        val displaySteps = if (currentSteps > targetSteps) targetSteps else currentSteps
        binding.textStepCount.text = "$displaySteps / $targetSteps"
        binding.progressWalk.progress = (displaySteps.toFloat() / targetSteps * 100).toInt()
    }

    private fun onMissionComplete() {
        val intent = Intent(this, SuccessActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        // Note: For Android 10+ (API 29+), ACTIVITY_RECOGNITION permission must be granted
        // Assuming it's already granted via Permission Setup screen for this prototype.
        stepSensor?.let {
            sensorManager.registerListener(walkDetector, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(walkDetector)
    }
}