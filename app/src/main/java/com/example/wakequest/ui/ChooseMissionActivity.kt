package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R

class ChooseMissionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_choose_mission)

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        btnBack?.setOnClickListener { finish() }

        val itemShakeMission = findViewById<LinearLayout>(R.id.itemShakeMission)
        itemShakeMission?.setOnClickListener {
            returnSelectedMission("SHAKE", "Shake phone")
        }

        val itemWalkMission = findViewById<LinearLayout>(R.id.itemWalkMission)
        itemWalkMission?.setOnClickListener {
            returnSelectedMission("WALK", "Walk steps")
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