package com.example.wakequest

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.data.SyncRepository
import com.example.wakequest.databinding.ActivityMainBinding
import com.example.wakequest.ui.AlarmAdapter
import com.example.wakequest.ui.NewAlarmActivity
import com.example.wakequest.ui.RingingActivity
import com.example.wakequest.ui.SettingsActivity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var alarmAdapter: AlarmAdapter
    private lateinit var syncRepository: SyncRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply Dark Mode setting on app start
        val settingsRepo = SettingsRepository(this)
        if (settingsRepo.isDarkModeEnabled()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        syncRepository = SyncRepository(this)

        // Setup RecyclerView & Adapter
        setupRecyclerView()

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
        // Refresh alarm list and reschedule when returning to MainActivity
        loadAlarmsFromDatabase()
        val ownerUid = FirebaseAuth.getInstance().currentUser?.uid
        AlarmScheduler(applicationContext).rescheduleAll(ownerUid)
    }

    private fun setupRecyclerView() {
        alarmAdapter = AlarmAdapter(
            onToggleAlarm = { alarm, isChecked ->
                toggleAlarmState(alarm, isChecked)
            },
            onClickAlarm = { alarm ->
                // Edit alarm
                val intent = Intent(this, NewAlarmActivity::class.java).apply {
                    putExtra("EXTRA_ALARM_ID", alarm.alarmId)
                    putExtra("EXTRA_SYNC_ID", alarm.syncId)
                }
                startActivity(intent)
            },
            onDeleteAlarm = { alarm ->
                // Confirm delete
                AlertDialog.Builder(this)
                    .setTitle("Delete Alarm")
                    .setMessage("Are you sure you want to delete this alarm?")
                    .setPositiveButton("Delete") { _, _ ->
                        deleteAlarm(alarm)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.recyclerViewAlarms.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewAlarms.adapter = alarmAdapter
    }

    private fun loadAlarmsFromDatabase() {
        lifecycleScope.launch(Dispatchers.IO) {
            val alarms = syncRepository.getAllAlarms()
            withContext(Dispatchers.Main) {
                alarmAdapter.submitList(alarms)
            }
        }
    }

    private fun toggleAlarmState(alarm: Alarm, isChecked: Boolean) {
        lifecycleScope.launch(Dispatchers.IO) {
            val updatedAlarm = alarm.copy(isEnabled = isChecked)
            syncRepository.updateAlarm(updatedAlarm)
            
            val ownerUid = FirebaseAuth.getInstance().currentUser?.uid
            val scheduler = AlarmScheduler(applicationContext)
            if (isChecked) {
                scheduler.schedule(updatedAlarm, ownerUid)
            } else {
                scheduler.cancel(updatedAlarm, ownerUid)
            }
        }
    }

    private fun deleteAlarm(alarm: Alarm) {
        lifecycleScope.launch(Dispatchers.IO) {
            val ownerUid = FirebaseAuth.getInstance().currentUser?.uid
            AlarmScheduler(applicationContext).cancel(alarm, ownerUid)
            syncRepository.deleteAlarm(alarm)
            loadAlarmsFromDatabase()
        }
    }
}
