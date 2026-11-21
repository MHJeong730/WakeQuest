package com.example.wakequest.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.mission.LightDetector
import com.google.android.material.progressindicator.CircularProgressIndicator

class LightMissionExecutionActivity : AppCompatActivity() {

    private lateinit var sensorManager: SensorManager
    private var lightSensor: Sensor? = null
    private lateinit var lightDetector: LightDetector

    private val targetLux = 100.0f
    private val requiredDurationMs = 1500L // 1.5 seconds

    private var currentLux = 0.0f
    private var startTimeMs: Long? = null
    private var isMissionCompleted = false

    private lateinit var textLuxValue: TextView
    private lateinit var textInstruction: TextView
    private lateinit var textMissionComplete: TextView
    private lateinit var progressLight: CircularProgressIndicator

    private val handler = Handler(Looper.getMainLooper())
    private val checkProgressRunnable = object : Runnable {
        override fun run() {
            if (isMissionCompleted) return

            val startTime = startTimeMs
            if (startTime != null && currentLux >= targetLux) {
                val elapsedTime = System.currentTimeMillis() - startTime
                val progressPercentage = ((elapsedTime.toFloat() / requiredDurationMs) * 100).toInt().coerceIn(0, 100)
                progressLight.progress = progressPercentage

                if (elapsedTime >= requiredDurationMs) {
                    onMissionComplete()
                    return
                }
                handler.postDelayed(this, 50L)
            } else {
                progressLight.progress = ((currentLux / targetLux) * 100).toInt().coerceIn(0, 99)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_light_mission_execution)

        textLuxValue = findViewById(R.id.textLuxValue)
        textInstruction = findViewById(R.id.textInstruction)
        textMissionComplete = findViewById(R.id.textMissionComplete)
        progressLight = findViewById(R.id.progressLight)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        if (lightSensor == null) {
            textLuxValue.text = "N/A"
            textInstruction.text = "This device does not support a light sensor."
            return
        }

        lightDetector = LightDetector { lux ->
            onLuxChanged(lux)
        }
    }

    private fun onLuxChanged(lux: Float) {
        if (isMissionCompleted) return

        currentLux = lux
        textLuxValue.text = "${lux.toInt()} lux"

        if (lux >= targetLux) {
            if (startTimeMs == null) {
                startTimeMs = System.currentTimeMillis()
                handler.post(checkProgressRunnable)
            }
        } else {
            startTimeMs = null
            handler.removeCallbacks(checkProgressRunnable)
            progressLight.progress = ((lux / targetLux) * 100).toInt().coerceIn(0, 99)
        }
    }

    private fun onMissionComplete() {
        isMissionCompleted = true
        handler.removeCallbacks(checkProgressRunnable)
        progressLight.progress = 100

        textInstruction.visibility = View.GONE
        textMissionComplete.visibility = View.VISIBLE

        lightSensor?.let {
            sensorManager.unregisterListener(lightDetector)
        }

        // Delay and navigate to success screen
        handler.postDelayed({
            val intent = android.content.Intent(this, SuccessActivity::class.java)
            startActivity(intent)
            finish()
        }, 1500)
    }

    override fun onResume() {
        super.onResume()
        if (!isMissionCompleted) {
            lightSensor?.let {
                sensorManager.registerListener(lightDetector, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(checkProgressRunnable)
        if (lightSensor != null) {
            sensorManager.unregisterListener(lightDetector)
        }
    }
}
