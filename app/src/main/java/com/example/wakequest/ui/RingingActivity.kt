package com.example.wakequest.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.alarm.AlarmReceiver
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.AppDatabase
import com.example.wakequest.databinding.ActivityRingingBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class RingingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRingingBinding
    private var alarmId: Int = -1
    private var currentMissionType: String = "SHAKE"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Turn on screen and display over lock screen
        turnOnScreenAndShowOnLock()

        binding = ActivityRingingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        alarmId = intent.getIntExtra(AlarmReceiver.EXTRA_ALARM_ID, -1)
        Log.d(TAG, "RingingActivity started with alarmId = $alarmId")

        // Fetch alarm details from Room DB using getAlarmById
        loadAlarmDetails()

        binding.btnStartMission.setOnClickListener {
            val destinationClass = when (currentMissionType) {
                "WALK" -> WalkMissionExecutionActivity::class.java
                "FLIP" -> FlipMissionExecutionActivity::class.java
                "LIGHT" -> LightMissionExecutionActivity::class.java
                else -> ShakeMissionExecutionActivity::class.java
            }

            val missionIntent = Intent(this, destinationClass).apply {
                putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            }
            startActivity(missionIntent)
            finish() // Close ringing screen
        }

        binding.btnEmergencySnooze.setOnClickListener {
            finish() // For now, just close
        }
    }

    private fun loadAlarmDetails() {
        if (alarmId == -1) return

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(applicationContext)
            val alarm = db.alarmDao().getAlarmById(alarmId)

            withContext(Dispatchers.Main) {
                alarm?.let {
                    currentMissionType = it.missionType
                    updateUiWithAlarm(it)
                }
            }
        }
    }

    private fun updateUiWithAlarm(alarm: Alarm) {
        val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute)
        binding.textAlarmTime.text = formattedTime

        if (alarm.alarmName.isNotEmpty()) {
            binding.textAlarmSubtitle.text = alarm.alarmName
        }

        binding.textRingingMissionTitle.text = when (alarm.missionType) {
            "WALK" -> "Walk steps"
            "FLIP" -> "Flip phone face-down"
            "LIGHT" -> "Turn on the light"
            else -> "Shake phone 10x"
        }
    }

    private fun turnOnScreenAndShowOnLock() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        private const val TAG = "RingingActivity"
    }
}
