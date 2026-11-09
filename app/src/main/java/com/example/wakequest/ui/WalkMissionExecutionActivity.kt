package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.mission.WalkDetector
import com.google.android.material.progressindicator.LinearProgressIndicator

class WalkMissionExecutionActivity : AppCompatActivity() {

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var walkDetector: WalkDetector

    private val targetSteps = 50
    private var currentSteps = 0

    private lateinit var textStepCount: TextView
    private lateinit var progressWalk: LinearProgressIndicator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_walk_mission_execution)

        textStepCount = findViewById(R.id.textStepCount)
        progressWalk = findViewById(R.id.progressWalk)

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
        textStepCount.text = "$displaySteps / $targetSteps"
        progressWalk.progress = (displaySteps.toFloat() / targetSteps * 100).toInt()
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