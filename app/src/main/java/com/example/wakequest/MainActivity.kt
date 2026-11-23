package com.example.wakequest

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.wakequest.alarm.AlarmNotificationHelper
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

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d(TAG, "POST_NOTIFICATIONS permission granted")
        } else {
            Log.w(TAG, "POST_NOTIFICATIONS permission denied")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Notification Channel & Request Permission
        AlarmNotificationHelper.createNotificationChannel(this)
        checkAndRequestNotificationPermission()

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
                    // TODO: Navigate to StatsActivity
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

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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

    companion object {
        private const val TAG = "MainActivity"
    }
}
