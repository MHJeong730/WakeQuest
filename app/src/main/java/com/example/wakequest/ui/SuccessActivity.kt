package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.MainActivity
import com.example.wakequest.data.StatsRepository
import com.example.wakequest.databinding.ActivitySuccessBinding
import com.example.wakequest.mission.BackupMissionTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        BackupMissionTimer.notifyMissionCompleted()
        BackupMissionTimer.cancel()

        // Record successful wake-up event
        lifecycleScope.launch(Dispatchers.IO) {
            StatsRepository(applicationContext).recordWakeup(missionType = "Shake", isSuccess = true)
        }
        
        binding.btnDone.setOnClickListener {
            // Return to main screen, clearing backstack
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}