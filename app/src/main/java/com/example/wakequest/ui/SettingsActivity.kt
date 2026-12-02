package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.databinding.ActivitySettingsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        settingsRepository = SettingsRepository(this)

        // Setup Dark Mode Switch
        binding.switchDarkMode.isChecked = settingsRepository.isDarkModeEnabled()
        
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch(Dispatchers.IO) {
                settingsRepository.setDarkModeEnabled(isChecked)
            }
        }

        // Setup Gradual Volume Switch
        binding.switchGradualVolume.isChecked = settingsRepository.isGradualVolumeEnabled()
        binding.switchGradualVolume.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch(Dispatchers.IO) {
                settingsRepository.setGradualVolume(isChecked)
            }
        }

        // Setup Emergency Snooze Dialog
        binding.rowEmergencySnooze.setOnClickListener {
            val options = arrayOf("0x", "1x 5 min", "2x 5 min", "3x 5 min")
            AlertDialog.Builder(this)
                .setTitle("Emergency Snooze")
                .setItems(options) { _, which ->
                    val (count, min) = when (which) {
                        0 -> Pair(0, 0)
                        1 -> Pair(1, 5)
                        2 -> Pair(2, 5)
                        else -> Pair(3, 5)
                    }
                    lifecycleScope.launch(Dispatchers.IO) {
                        settingsRepository.setSnoozeConfig(count, min)
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            updateSettingsUI()
                        }
                    }
                }.show()
        }

        // Setup Mission Timeout Dialog
        binding.rowMissionTimeout.setOnClickListener {
            val options = arrayOf("5 min", "10 min", "15 min", "20 min", "30 min")
            val minutesArray = arrayOf(5, 10, 15, 20, 30)
            AlertDialog.Builder(this)
                .setTitle("Mission Timeout")
                .setItems(options) { _, which ->
                    val selected = minutesArray[which]
                    if (selected <= settingsRepository.getBackupAfterMinutes()) {
                        Toast.makeText(this, "Timeout must be greater than backup time", Toast.LENGTH_SHORT).show()
                        return@setItems
                    }
                    lifecycleScope.launch(Dispatchers.IO) {
                        settingsRepository.setMissionTimeout(selected)
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            updateSettingsUI()
                        }
                    }
                }.show()
        }

        // Setup Backup Mission After Dialog
        binding.rowBackupMission.setOnClickListener {
            val options = arrayOf("1 min", "3 min", "5 min", "10 min")
            val minutesArray = arrayOf(1, 3, 5, 10)
            AlertDialog.Builder(this)
                .setTitle("Backup Mission After")
                .setItems(options) { _, which ->
                    val selected = minutesArray[which]
                    if (selected >= settingsRepository.getMissionTimeoutMinutes()) {
                        Toast.makeText(this, "Backup time must be less than mission timeout", Toast.LENGTH_SHORT).show()
                        return@setItems
                    }
                    lifecycleScope.launch(Dispatchers.IO) {
                        settingsRepository.setBackupAfter(selected)
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            updateSettingsUI()
                        }
                    }
                }.show()
        }

        updateSettingsUI()

        binding.rowAccount.setOnClickListener {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null) {
                // Log Out
                FirebaseAuth.getInstance().signOut()
                Toast.makeText(this, getString(R.string.msg_logout_success), Toast.LENGTH_SHORT).show()
                updateAccountUI(null)
            } else {
                // Open Login/Signup
                startActivity(Intent(this, AuthActivity::class.java))
            }
        }

        binding.bottomNavigation.selectedItemId = R.id.nav_settings
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_alarms -> {
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                    true
                }
                R.id.nav_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                    true
                }
                R.id.nav_settings -> true
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateAccountUI(FirebaseAuth.getInstance().currentUser)
        lifecycleScope.launch(Dispatchers.IO) {
            settingsRepository.syncCloudSettings()
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                binding.switchDarkMode.isChecked = settingsRepository.isDarkModeEnabled()
                updateSettingsUI()
            }
        }
    }

    private fun updateSettingsUI() {
        val (snoozeCount, snoozeMin) = settingsRepository.getSnoozeConfig()
        binding.textSnoozeValue.text = if (snoozeCount > 0) "${snoozeCount}x ${snoozeMin} min >" else "Off >"
        binding.textTimeoutValue.text = "${settingsRepository.getMissionTimeoutMinutes()} min >"
        binding.textBackupValue.text = "${settingsRepository.getBackupAfterMinutes()} min >"
        binding.switchGradualVolume.isChecked = settingsRepository.isGradualVolumeEnabled()
    }

    private fun updateAccountUI(user: FirebaseUser?) {
        if (user != null) {
            binding.textAccountAction.setText(R.string.action_logout)
            binding.textUserEmail.text = user.email ?: ""
        } else {
            binding.textAccountAction.setText(R.string.action_login_signup)
            binding.textUserEmail.text = ""
        }
    }
}