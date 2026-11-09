package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R

class NewAlarmActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_new_alarm)

        // Close button (Cancel)
        val btnCancel = findViewById<ImageView>(R.id.btnCancel)
        btnCancel.setOnClickListener {
            finish() // Return to MainActivity
        }

        // Save button
        val btnSave = findViewById<TextView>(R.id.btnSave)
        btnSave.setOnClickListener {
            // TODO: Save alarm to database
            finish()
        }

        // Navigate to Choose Mission
        // We find the LinearLayout acting as the mission badge button
        val boxMission = findViewById<LinearLayout>(R.id.badgeMission) ?: return
        
        boxMission.setOnClickListener {
            val intent = Intent(this, ChooseMissionActivity::class.java)
            startActivity(intent)
        }
    }
}