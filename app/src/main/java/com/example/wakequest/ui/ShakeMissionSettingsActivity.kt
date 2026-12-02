package com.example.wakequest.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityShakeMissionSettingsBinding

class ShakeMissionSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShakeMissionSettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShakeMissionSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            finish()
        }
    }
}