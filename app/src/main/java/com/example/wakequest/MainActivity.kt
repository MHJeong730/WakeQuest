package com.example.wakequest

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.wakequest.ui.ChooseMissionActivity
import com.example.wakequest.ui.NewAlarmActivity
import com.example.wakequest.ui.RingingActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Setup Floating Action Button to navigate to NewAlarmActivity
        val fabAddAlarm = findViewById<FloatingActionButton>(R.id.fabAddAlarm)
        fabAddAlarm.setOnClickListener {
            val intent = Intent(this, NewAlarmActivity::class.java)
            startActivity(intent)
        }

        // Setup Bottom Navigation
        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.selectedItemId = R.id.nav_alarms
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_alarms -> true
                R.id.nav_stats -> {
                    // TODO: Navigate to StatsActivity
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, com.example.wakequest.ui.SettingsActivity::class.java))
                    // finish() // Do not finish MainActivity so we can return easily
                    true
                }
                else -> false
            }
        }
        
        // TEMPORARY: For testing Ringing screen, long press FAB
        fabAddAlarm.setOnLongClickListener {
            val intent = Intent(this, RingingActivity::class.java)
            startActivity(intent)
            true
        }
    }
}