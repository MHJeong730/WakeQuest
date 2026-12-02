package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.AlarmTimeCalculator
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.Day
import com.example.wakequest.data.SyncRepository
import com.example.wakequest.databinding.ActivityNewAlarmBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime

class NewAlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewAlarmBinding
    private val selectedDays = mutableSetOf<Day>()
    private var selectedMissionId: String = "SHAKE"
    private var selectedRingtoneName: String? = null
    private var selectedRingtoneUrl: String? = null
    
    private var existingAlarmId: Int = -1
    private var existingSyncId: String? = null

    private val chooseMissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val missionId = result.data?.getStringExtra("EXTRA_MISSION_ID") ?: "SHAKE"
            val missionName = result.data?.getStringExtra("EXTRA_MISSION_NAME") ?: "Shake phone"

            selectedMissionId = missionId
            binding.textSelectedMission.text = "$missionName >"
            binding.textSelectedMission.isSelected = true
        }
    }

    private val searchRingtoneLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val ringtoneName = result.data?.getStringExtra("EXTRA_RINGTONE_NAME")
            val ringtoneUrl = result.data?.getStringExtra("EXTRA_RINGTONE_URL")
            if (ringtoneName != null) {
                selectedRingtoneName = ringtoneName
                selectedRingtoneUrl = ringtoneUrl
                binding.textSelectedRingtone.text = "$ringtoneName >"
                binding.textSelectedRingtone.isSelected = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewAlarmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        existingAlarmId = intent.getIntExtra("EXTRA_ALARM_ID", -1)
        existingSyncId = intent.getStringExtra("EXTRA_SYNC_ID")

        binding.btnCancel.setOnClickListener { finish() }

        // Setup Day Toggles
        setupDayToggles()

        if (existingAlarmId != -1) {
            loadExistingAlarm(existingAlarmId)
        }

        // Setup TimePicker listener for Remaining Time update
        binding.timePicker.setOnTimeChangedListener { _, _, _ ->
            updateRemainingTime()
        }

        binding.btnSave.setOnClickListener {
            val hour24 = binding.timePicker.hour
            val minute = binding.timePicker.minute
            val isPm = hour24 >= 12
            val alarmName = binding.editAlarmName.text.toString().ifEmpty { "Alarm" }
            
            // Calculate exact target time for toast
            val targetTime = AlarmTimeCalculator.calculateNextAlarmTime(hour24, minute, selectedDays)
            val remainingText = AlarmTimeCalculator.formatRemainingTime(targetTime)
            
            val alarmToSave = Alarm(
                alarmId = if (existingAlarmId != -1) existingAlarmId else 0,
                syncId = existingSyncId ?: java.util.UUID.randomUUID().toString(),
                alarmName = alarmName,
                hour = hour24,
                minute = minute,
                isPm = isPm,
                repeatDays = selectedDays,
                missionType = selectedMissionId,
                ringtoneName = selectedRingtoneName,
                ringtoneUrl = selectedRingtoneUrl,
                isEnabled = true
            )

            lifecycleScope.launch(Dispatchers.IO) { 
                val repository = SyncRepository(applicationContext)
                if (existingAlarmId != -1) {
                    repository.updateAlarm(alarmToSave)
                } else {
                    repository.addAlarm(alarmToSave)
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@NewAlarmActivity, remainingText, Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }

        // Ringtone selection flow
        binding.boxRingtone.setOnClickListener {
            val intent = Intent(this, SearchRingtoneActivity::class.java)
            searchRingtoneLauncher.launch(intent)
        }
        
        
        // Mission selection flow
        binding.badgeMission.setOnClickListener {
            val intent = Intent(this, ChooseMissionActivity::class.java)
            chooseMissionLauncher.launch(intent)
        }
        
        // Initial remaining time
        updateRemainingTime()
    }

    private fun updateRemainingTime() {
        val targetTime = AlarmTimeCalculator.calculateNextAlarmTime(
            binding.timePicker.hour,
            binding.timePicker.minute,
            selectedDays
        )
        binding.textRemainingTime.text = AlarmTimeCalculator.formatRemainingTime(targetTime)
    }

    private fun setupDayToggles() {
        val dayMap: Map<TextView, Day> = mapOf(
            binding.mon to Day.MONDAY,
            binding.tue to Day.TUESDAY,
            binding.wed to Day.WEDNESDAY,
            binding.thu to Day.THURSDAY,
            binding.fri to Day.FRIDAY,
            binding.sat to Day.SATURDAY,
            binding.sun to Day.SUNDAY
        )

        dayMap.forEach { (textView, day) ->
            textView.setOnClickListener {
                if (selectedDays.contains(day)) {
                    selectedDays.remove(day)
                    textView.isSelected = false
                } else {
                    selectedDays.add(day)
                    textView.isSelected = true
                }
                updateRemainingTime()
            }
        }
    }

    private fun loadExistingAlarm(id: Int) {
        lifecycleScope.launch(Dispatchers.IO) {
            val repository = SyncRepository(applicationContext)
            val alarms = repository.getAllAlarms()
            val alarm = alarms.find { it.alarmId == id }
            if (alarm != null) {
                withContext(Dispatchers.Main) {
                    binding.editAlarmName.setText(alarm.alarmName)
                    binding.timePicker.hour = alarm.hour
                    binding.timePicker.minute = alarm.minute
                    selectedMissionId = alarm.missionType
                    selectedRingtoneName = alarm.ringtoneName
                    selectedRingtoneUrl = alarm.ringtoneUrl

                    if (!alarm.ringtoneName.isNullOrEmpty()) {
                        binding.textSelectedRingtone.text = "${alarm.ringtoneName} >"
                    }

                    selectedDays.clear()
                    selectedDays.addAll(alarm.repeatDays)

                    refreshDayChipsUI()
                    updateRemainingTime()
                }
            }
        }
    }

    private fun refreshDayChipsUI() {
        val dayMap: Map<TextView, Day> = mapOf(
            binding.mon to Day.MONDAY,
            binding.tue to Day.TUESDAY,
            binding.wed to Day.WEDNESDAY,
            binding.thu to Day.THURSDAY,
            binding.fri to Day.FRIDAY,
            binding.sat to Day.SATURDAY,
            binding.sun to Day.SUNDAY
        )
        dayMap.forEach { (textView, day) ->
            textView.isSelected = selectedDays.contains(day)
        }
    }
}
