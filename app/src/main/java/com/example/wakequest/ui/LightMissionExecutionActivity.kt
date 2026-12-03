package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityLightMissionExecutionBinding
import com.example.wakequest.mission.LightDetector

class LightMissionExecutionActivity : AppCompatActivity() {

    private lateinit var sensorManager: SensorManager
    private var lightSensor: Sensor? = null
    private lateinit var lightDetector: LightDetector

    private val targetLux = 100.0f
    private val requiredDurationMs = 1500L // 1.5 seconds

    private var currentLux = 0.0f
    private var startTimeMs: Long? = null
    private var isMissionCompleted = false

    private lateinit var binding: ActivityLightMissionExecutionBinding

    private val handler = Handler(Looper.getMainLooper())
    private val checkProgressRunnable = object : Runnable {
        override fun run() {
            if (isMissionCompleted) return

            val startTime = startTimeMs
            if (startTime != null && currentLux >= targetLux) {
                val elapsedTime = System.currentTimeMillis() - startTime
                val progressPercentage = ((elapsedTime.toFloat() / requiredDurationMs) * 100).toInt().coerceIn(0, 100)
                binding.progressLight.progress = progressPercentage

                if (elapsedTime >= requiredDurationMs) {
                    onMissionComplete()
                    return
                }
                handler.postDelayed(this, 50L)
            } else {
                binding.progressLight.progress = ((currentLux / targetLux) * 100).toInt().coerceIn(0, 99)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityLightMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        if (lightSensor == null) {
            binding.textLuxValue.text = "N/A"
            binding.textInstruction.text = "This device does not support a light sensor."
            return
        }

        lightDetector = LightDetector { lux ->
            onLuxChanged(lux)
        }
    }

    private fun onLuxChanged(lux: Float) {
        if (isMissionCompleted) return

        currentLux = lux
        binding.textLuxValue.text = "${lux.toInt()} lux"

        if (lux >= targetLux) {
            if (startTimeMs == null) {
                startTimeMs = System.currentTimeMillis()
                handler.post(checkProgressRunnable)
            }
        } else {
            startTimeMs = null
            handler.removeCallbacks(checkProgressRunnable)
            binding.progressLight.progress = ((lux / targetLux) * 100).toInt().coerceIn(0, 99)
        }
    }

    private fun onMissionComplete() {
        isMissionCompleted = true
        handler.removeCallbacks(checkProgressRunnable)
        binding.progressLight.progress = 100

        binding.textInstruction.visibility = View.GONE
        binding.textMissionComplete.visibility = View.VISIBLE

        lightSensor?.let {
            sensorManager.unregisterListener(lightDetector)
        }

        // Delay and navigate to success screen
        handler.postDelayed({
            val intent = Intent(this, SuccessActivity::class.java)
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
        handler.removeCallbacksAndMessages(null)
        if (lightSensor != null) {
            sensorManager.unregisterListener(lightDetector)
        }
    }
}
