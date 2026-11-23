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
import com.example.wakequest.databinding.ActivityNewAlarmBinding

class NewAlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewAlarmBinding

    private val chooseMissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val missionName = result.data?.getStringExtra("EXTRA_MISSION_NAME")
            if (missionName != null) {
                binding.textSelectedMission.text = "$missionName >"
                binding.textSelectedMission.isSelected = true
            }
        }
    }

    private val searchRingtoneLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val ringtoneName = result.data?.getStringExtra("EXTRA_RINGTONE_NAME")
            if (ringtoneName != null) {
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

        binding.btnSave.setOnClickListener {
            // TODO: Save alarm to database
            finish()
        }

        binding.boxRingtone.setOnClickListener {
            val intent = Intent(this, SearchRingtoneActivity::class.java)
            searchRingtoneLauncher.launch(intent)
        }

        binding.badgeMission.setOnClickListener {
            val intent = Intent(this, ChooseMissionActivity::class.java)
            chooseMissionLauncher.launch(intent)
        }
    }
}