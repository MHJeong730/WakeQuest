package com.example.wakequest.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityWalkMissionExecutionBinding
import com.example.wakequest.mission.MissionHost
import com.example.wakequest.mission.MissionType
import com.example.wakequest.mission.WalkDetector

class WalkMissionExecutionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWalkMissionExecutionBinding
    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var walkDetector: WalkDetector

    private var targetSteps = MissionType.WALK.defaultTarget
    private var currentSteps = 0
    private var completed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivityWalkMissionExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        targetSteps = MissionHost.target(this, MissionType.WALK)
        updateUI()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        walkDetector = WalkDetector { steps -> onStepDetected(steps) }
    }

    private fun onStepDetected(steps: Int) {
        if (completed) return
        currentSteps = steps
        updateUI()
        if (currentSteps >= targetSteps) {
            completed = true
            MissionHost.complete(this, MissionType.WALK)
        }
    }

    private fun updateUI() {
        val shown = currentSteps.coerceAtMost(targetSteps)
        binding.textStepCount.text = getString(R.string.progress_fraction, shown, targetSteps)
        binding.progressWalk.progress = shown * 100 / targetSteps
    }

    override fun onResume() {
        super.onResume()
        // ACTIVITY_RECOGNITION 권한은 권한 설정 화면(PR-D)에서 받는다. 없으면 울림 화면이 백업 미션으로 보낸다.
        stepSensor?.let {
            sensorManager.registerListener(walkDetector, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(walkDetector)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean =
        MissionHost.consumeVolumeKey(this, keyCode) || super.onKeyDown(keyCode, event)
}
