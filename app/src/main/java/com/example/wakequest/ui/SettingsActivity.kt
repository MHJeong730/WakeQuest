package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import android.widget.CompoundButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.AuthSession
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.databinding.ActivitySettingsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var settingsRepository: SettingsRepository

    private val darkModeListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
        onDarkModeToggled(isChecked)
    }
    private val gradualVolumeListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
        settingsRepository.setGradualVolume(isChecked)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        settingsRepository = SettingsRepository(this)

        binding.rowEmergencySnooze.setOnClickListener { showSnoozeDialog() }
        binding.rowMissionTimeout.setOnClickListener { showTimeoutDialog() }
        binding.rowBackupMission.setOnClickListener { showBackupDialog() }
        binding.rowPermissions.setOnClickListener {
            startActivity(Intent(this, PermissionSetupActivity::class.java))
        }

        binding.rowAccount.setOnClickListener { onAccountRowClicked() }
        setupBottomNavigation()

        updateSettingsUI()

        // 클라우드 설정은 화면을 처음 만들 때 한 번만 확인한다 (다크모드 전환으로 재생성될 때는 건너뜀).
        if (savedInstanceState == null) syncSettingsFromCloud()
    }

    override fun onResume() {
        super.onResume()
        updateAccountUI(FirebaseAuth.getInstance().currentUser)
        updateSettingsUI()
    }

    /** 1) 로컬 저장(클라우드는 백그라운드) → 2) 메인 스레드에서 테마 적용. 이 화면이 그 자리에서 새 테마로 다시 그려진다. */
    private fun onDarkModeToggled(isChecked: Boolean) {
        settingsRepository.setDarkMode(isChecked)
        ThemeHelper.apply(isChecked)
    }

    private fun syncSettingsFromCloud() {
        lifecycleScope.launch {
            val darkChanged = withContext(Dispatchers.IO) { settingsRepository.syncCloudSettings() }
            updateSettingsUI()
            if (darkChanged) ThemeHelper.apply(settingsRepository.isDarkModeEnabled())
        }
    }

    private fun showSnoozeDialog() {
        val options = arrayOf("Off", "1x 5 min", "2x 5 min", "3x 5 min")
        AlertDialog.Builder(this)
            .setTitle("Emergency Snooze")
            .setItems(options) { _, which ->
                settingsRepository.setSnoozeConfig(count = which, minutes = if (which == 0) 0 else 5)
                updateSettingsUI()
            }
            .show()
    }

    private fun showTimeoutDialog() {
        val minutes = arrayOf(5, 10, 15, 20, 30)
        AlertDialog.Builder(this)
            .setTitle("Mission Timeout")
            .setItems(minutes.map { "$it min" }.toTypedArray()) { _, which ->
                val selected = minutes[which]
                if (selected <= settingsRepository.getBackupAfterMinutes()) {
                    Toast.makeText(this, "Timeout must be greater than backup time", Toast.LENGTH_SHORT).show()
                } else {
                    settingsRepository.setMissionTimeout(selected)
                    updateSettingsUI()
                }
            }
            .show()
    }

    private fun showBackupDialog() {
        val minutes = arrayOf(1, 3, 5, 10)
        AlertDialog.Builder(this)
            .setTitle("Backup Mission After")
            .setItems(minutes.map { "$it min" }.toTypedArray()) { _, which ->
                val selected = minutes[which]
                if (selected >= settingsRepository.getMissionTimeoutMinutes()) {
                    Toast.makeText(this, "Backup time must be less than mission timeout", Toast.LENGTH_SHORT).show()
                } else {
                    settingsRepository.setBackupAfter(selected)
                    updateSettingsUI()
                }
            }
            .show()
    }

    private fun updateSettingsUI() {
        val (snoozeCount, snoozeMinutes) = settingsRepository.getSnoozeConfig()
        binding.textSnoozeValue.text = if (snoozeCount > 0) "${snoozeCount}x $snoozeMinutes min >" else "Off >"
        binding.textTimeoutValue.text = "${settingsRepository.getMissionTimeoutMinutes()} min >"
        binding.textBackupValue.text = "${settingsRepository.getBackupAfterMinutes()} min >"
        setSwitchSilently(binding.switchGradualVolume, settingsRepository.isGradualVolumeEnabled(), gradualVolumeListener)
        setSwitchSilently(binding.switchDarkMode, settingsRepository.isDarkModeEnabled(), darkModeListener)
    }

    /** 코드에서 스위치 값을 바꿀 때 리스너가 다시 실행되지 않게 한다. */
    private fun setSwitchSilently(
        button: CompoundButton,
        checked: Boolean,
        listener: CompoundButton.OnCheckedChangeListener
    ) {
        button.setOnCheckedChangeListener(null)
        button.isChecked = checked
        button.setOnCheckedChangeListener(listener)
    }

    private fun onAccountRowClicked() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            startActivity(Intent(this, AuthActivity::class.java))
            return
        }
        binding.rowAccount.isEnabled = false
        lifecycleScope.launch {
            AuthSession.signOut(applicationContext, user.uid)   // 계정 알람 예약 해제 → 로그아웃 → 게스트 알람 재예약
            binding.rowAccount.isEnabled = true
            Toast.makeText(this@SettingsActivity, getString(R.string.msg_logout_success), Toast.LENGTH_SHORT).show()
            updateAccountUI(null)
            updateSettingsUI()
            ThemeHelper.apply(settingsRepository.isDarkModeEnabled())   // 게스트 설정의 테마로
        }
    }

    private fun updateAccountUI(user: FirebaseUser?) {
        if (user != null) {
            binding.textAccountAction.setText(R.string.action_logout)
            val name = user.displayName?.takeIf { it.isNotBlank() }
            binding.textUserEmail.text = if (name != null) "$name (${user.email})" else user.email ?: ""
        } else {
            binding.textAccountAction.setText(R.string.action_login_signup)
            binding.textUserEmail.text = ""
        }
    }

    private fun setupBottomNavigation() {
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
}
