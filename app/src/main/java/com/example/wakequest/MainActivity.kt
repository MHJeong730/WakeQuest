package com.example.wakequest

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.databinding.ActivityMainBinding
import com.example.wakequest.ui.NewAlarmActivity
import com.example.wakequest.ui.RingingActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Floating Action Button to navigate to NewAlarmActivity
        binding.fabAddAlarm.setOnClickListener {
            val intent = Intent(this, NewAlarmActivity::class.java)
            startActivity(intent)
        }

        // Setup Bottom Navigation
        binding.bottomNavigation.selectedItemId = R.id.nav_alarms
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_alarms -> true
                R.id.nav_stats -> {
                    // TODO: Navigate to StatsActivity
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, com.example.wakequest.ui.SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
        
        // TEMPORARY: For testing Ringing screen, long press FAB
        binding.fabAddAlarm.setOnLongClickListener {
            val intent = Intent(this, RingingActivity::class.java)
            startActivity(intent)
            true
        }
    }
}