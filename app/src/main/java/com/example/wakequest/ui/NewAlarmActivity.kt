package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.alarm.AlarmScheduler
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.AppDatabase
import com.example.wakequest.data.Day
import com.example.wakequest.databinding.ActivityNewAlarmBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NewAlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewAlarmBinding
    private val selectedDays = mutableSetOf<Day>()
    private var selectedMissionId: String = "SHAKE" // default mission is selected, so the selectedMissionId is "SHAKE"
    private var selectedRingtoneName: String? = null   // a variable to store the selected ringtone name
    private var selectedRingtoneUrl: String? = null    // a variable to store the selected ringtone url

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

        binding.btnCancel.setOnClickListener { finish() }

        // Setup Day Toggles
        setupDayToggles()

        binding.btnSave.setOnClickListener {
            // 1. read time from TimePicker (in 24-hour format 0..23)
            val hour24 = binding.timePicker.hour // 0..23
            val minute = binding.timePicker.minute
            val isPm = hour24 >= 12

            // 2. read label text from EditText
            val alarmName = binding.editAlarmName.text.toString().ifEmpty { "Alarm" }

            // 3. Create Alarm entity (storing hour in 24-hour format) & save to Room DB
            val newAlarm = Alarm(
                alarmName = alarmName,
                hour = hour24,
                minute = minute,
                isPm = isPm,
                repeatDays = selectedDays,
                missionType = selectedMissionId,
                ringtoneName = selectedRingtoneName ,
                ringtoneUrl = selectedRingtoneUrl
            )

            lifecycleScope.launch(Dispatchers.IO) { // start new coroutine so that the screen do not stop
                val db = AppDatabase.getDatabase(applicationContext)
                val generatedId = db.alarmDao().addAlarm(newAlarm)
                
                val savedAlarm = newAlarm.copy(alarmId = generatedId.toInt())
                val alarmScheduler = AlarmScheduler(applicationContext)
                if (savedAlarm.isEnabled) {
                    alarmScheduler.schedule(savedAlarm)
                }

                withContext(Dispatchers.Main) {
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
            }
        }
    }
}
