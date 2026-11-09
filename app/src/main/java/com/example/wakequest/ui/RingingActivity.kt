package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.R

class RingingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ringing)
        
        val btnStartMission = findViewById<Button>(R.id.btnStartMission)
        btnStartMission.setOnClickListener {
            val intent = Intent(this, ShakeMissionExecutionActivity::class.java)
            startActivity(intent)
            finish() // Close ringing screen
        }
        
        val btnEmergencySnooze = findViewById<TextView>(R.id.btnEmergencySnooze)
        btnEmergencySnooze.setOnClickListener {
            finish() // For now, just close
        }
    }
}