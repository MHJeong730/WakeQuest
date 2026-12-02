package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityChooseMissionBinding

class ChooseMissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChooseMissionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChooseMissionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.itemShakeMission.setOnClickListener {
            returnSelectedMission("SHAKE", "Shake phone")
        }

        binding.itemWalkMission.setOnClickListener {
            returnSelectedMission("WALK", "Walk steps")
        }

        binding.itemLightMission.setOnClickListener {
            returnSelectedMission("LIGHT", "Turn on the light")
        }

        binding.itemScanMission.setOnClickListener {
            returnSelectedMission("SCAN", "Scan a code")
        }
    }

    private fun returnSelectedMission(missionId: String, missionName: String) {
        val resultIntent = Intent()
        resultIntent.putExtra("EXTRA_MISSION_ID", missionId)
        resultIntent.putExtra("EXTRA_MISSION_NAME", missionName)
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }
}
