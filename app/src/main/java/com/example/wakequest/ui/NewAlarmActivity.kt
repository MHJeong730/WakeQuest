package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.TimePicker
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R
import com.example.wakequest.data.Day

class NewAlarmActivity : AppCompatActivity() {

    private lateinit var textSelectedMission: TextView

    private val chooseMissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val missionName = result.data?.getStringExtra("EXTRA_MISSION_NAME")
            if (missionName != null) {
                textSelectedMission.text = "$missionName >"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_new_alarm)

        val btnCancel = findViewById<ImageView>(R.id.btnCancel)
        btnCancel.setOnClickListener { finish() }

        val btnSave = findViewById<TextView>(R.id.btnSave)
        btnSave.setOnClickListener {
            // 1. read time from TimePicker
            val timePicker = findViewById<TimePicker>(R.id.timePicker)
            val hour24 = timePicker.hour // 0..23 (Kotlin 24시간 형식)
            val minute = timePicker.minute

            val isPm = hour24 >= 12

            // 2. read label text from EditText
            val editAlarmName = findViewById<EditText>(R.id.editAlarmName)
            val alarmName = editAlarmName.text.toString().ifEmpty { "Alarm" }

            // 3. read
            // TODO: Save alarm to database
            finish()
        }

        // Mission selection flow
        val boxMission = findViewById<LinearLayout>(R.id.badgeMission)
        textSelectedMission = findViewById(R.id.textSelectedMission)

        boxMission?.setOnClickListener {
            val intent = Intent(this, ChooseMissionActivity::class.java)
            chooseMissionLauncher.launch(intent)
        }
    }
}