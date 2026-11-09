package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R

class ChooseMissionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_choose_mission)

        // For now, we simulate clicking the first "Shake phone" item
        // Note: You will need to add an ID to the LinearLayout in activity_choose_mission.xml
        // Let's assume you added android:id="@+id/itemShakeMission" to it.
        val itemShakeMission = findViewById<LinearLayout>(R.id.itemShakeMission)
        itemShakeMission?.setOnClickListener {
            val intent = Intent(this, ShakeMissionSettingsActivity::class.java)
            startActivity(intent)
        }
    }
}