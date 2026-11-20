package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.data.Day
import com.example.wakequest.databinding.ActivityNewAlarmBinding

class NewAlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewAlarmBinding
    private val selectedDays = mutableSetOf<Day>()

    private val chooseMissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val missionName = result.data?.getStringExtra("EXTRA_MISSION_NAME")
            if (missionName != null) {
                binding.textSelectedMission.text = "$missionName >"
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
            // 1. read time from TimePicker
            val hour24 = binding.timePicker.hour // 0..23 (Kotlin 24시간 형식)
            val minute = binding.timePicker.minute

            val isPm = hour24 >= 12

            // 2. read label text from EditText
            val alarmName = binding.editAlarmName.text.toString().ifEmpty { "Alarm" }

            // 3. read
            // TODO: Save alarm to database
            finish()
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
