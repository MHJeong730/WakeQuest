package com.example.wakequest

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.AppDatabase
import com.example.wakequest.databinding.ActivityMainBinding
import com.example.wakequest.ui.AlarmAdapter
import com.example.wakequest.ui.NewAlarmActivity
import com.example.wakequest.ui.RingingActivity
import com.example.wakequest.ui.SettingsActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var alarmAdapter: AlarmAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply Dark Mode setting on app start
        val sharedPref = getSharedPreferences("wakequest_prefs", Context.MODE_PRIVATE)
        val isDarkModeOn = sharedPref.getBoolean("DARK_MODE", false)
        if (isDarkModeOn) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup RecyclerView & Adapter
        setupRecyclerView()

        // Setup Floating Action Button to navigate to NewAlarmActivity
        binding.fabAddAlarm.setOnClickListener {
            val intent = Intent(this, NewAlarmActivity::class.java)
            startActivity(intent)
        }

        // TEMPORARY: For testing Ringing screen, long press FAB
        binding.fabAddAlarm.setOnLongClickListener {
            val intent = Intent(this, RingingActivity::class.java)
            startActivity(intent)
            true
        }

        // Setup Bottom Navigation
        binding.bottomNavigation.selectedItemId = R.id.nav_alarms
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_alarms -> true
                R.id.nav_stats -> {
                    startActivity(Intent(this, com.example.wakequest.ui.StatsActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh alarm list when returning to MainActivity
        loadAlarmsFromDatabase()
    }

    private fun setupRecyclerView() {
        alarmAdapter = AlarmAdapter(
            onToggleAlarm = { alarm, isChecked ->
                toggleAlarmState(alarm, isChecked)
            }
        )
        binding.recyclerViewAlarms.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewAlarms.adapter = alarmAdapter
    }

    private fun loadAlarmsFromDatabase() {
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(applicationContext)
            val alarms = db.alarmDao().getAllAlarm()
            withContext(Dispatchers.Main) {
                alarmAdapter.submitList(alarms)
            }
        }
    }

    private fun toggleAlarmState(alarm: Alarm, isChecked: Boolean) {
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(applicationContext)
            val updatedAlarm = alarm.copy(isEnabled = isChecked)
            db.alarmDao().updateAlarm(updatedAlarm)
        }
    }
}
