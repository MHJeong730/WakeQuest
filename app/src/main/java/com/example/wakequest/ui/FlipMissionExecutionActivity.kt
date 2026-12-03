package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityFlipMissionExecutionBinding
import com.example.wakequest.mission.FlipDetector

class FlipMissionExecutionActivity : AppCompatActivity() {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var proximity: Sensor? = null
    private lateinit var flipDetector: FlipDetector
    
    private lateinit var binding: ActivityFlipMissionExecutionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityFlipMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        flipDetector = FlipDetector {
            onMissionComplete()
        }
    }

    private fun onMissionComplete() {
        val intent = Intent(this, SuccessActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(flipDetector, it, SensorManager.SENSOR_DELAY_UI)
        }
        proximity?.let {
            sensorManager.registerListener(flipDetector, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(flipDetector)
    }
}