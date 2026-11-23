package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityRingingBinding

class RingingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRingingBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRingingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        binding.btnStartMission.setOnClickListener {
            val intent = Intent(this, ShakeMissionExecutionActivity::class.java)
            startActivity(intent)
            finish() // Close ringing screen
        }
        
        binding.btnEmergencySnooze.setOnClickListener {
            finish() // For now, just close
        }
    }
}