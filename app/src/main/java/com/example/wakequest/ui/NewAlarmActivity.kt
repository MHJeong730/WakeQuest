package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R

class NewAlarmActivity : AppCompatActivity() {

    private lateinit var textSelectedMission: TextView
    private lateinit var textSelectedRingtone: TextView

    private val chooseMissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val missionName = result.data?.getStringExtra("EXTRA_MISSION_NAME")
            if (missionName != null) {
                textSelectedMission.text = "$missionName >"
                textSelectedMission.isSelected = true
            }
        }
    }

    private val searchRingtoneLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val ringtoneName = result.data?.getStringExtra("EXTRA_RINGTONE_NAME")
            if (ringtoneName != null) {
                textSelectedRingtone.text = "$ringtoneName >"
                textSelectedRingtone.isSelected = true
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
            // TODO: Save alarm to database
            finish()
        }

        // Ringtone selection flow
        val boxRingtone = findViewById<LinearLayout>(R.id.boxRingtone)
        textSelectedRingtone = findViewById(R.id.textSelectedRingtone)
        
        boxRingtone?.setOnClickListener {
            val intent = Intent(this, SearchRingtoneActivity::class.java)
            searchRingtoneLauncher.launch(intent)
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