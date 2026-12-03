package com.example.wakequest

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.RingtoneCache
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.data.SyncRepository
import com.example.wakequest.databinding.ActivityMainBinding
import com.example.wakequest.ui.AlarmAdapter
import com.example.wakequest.ui.NewAlarmActivity
import com.example.wakequest.ui.SettingsActivity
import com.example.wakequest.ui.StatsActivity
import com.example.wakequest.ui.ThemeHelper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var alarmAdapter: AlarmAdapter
    private lateinit var syncRepository: SyncRepository
    private var exactAlarmDialogShown = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(this, R.string.msg_notification_needed, Toast.LENGTH_LONG).show()
            }
            checkFullScreenIntentPermission()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // 저장된 테마 적용 (이미 같은 모드면 아무 일도 하지 않음)
        ThemeHelper.apply(SettingsRepository(this).isDarkModeEnabled())

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        syncRepository = SyncRepository(applicationContext)
        setupRecyclerView()

        binding.fabAddAlarm.setOnClickListener {
            startActivity(Intent(this, NewAlarmActivity::class.java))
        }

        binding.bottomNavigation.selectedItemId = R.id.nav_alarms
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_alarms -> true
                R.id.nav_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java).apply {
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

        if (savedInstanceState == null) requestAlarmPermissionsIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        loadAlarmsFromDatabase()
    }

    private fun setupRecyclerView() {
        alarmAdapter = AlarmAdapter(
            onToggleAlarm = { alarm, isChecked -> toggleAlarmState(alarm, isChecked) },
            onClickAlarm = { alarm ->
                startActivity(Intent(this, NewAlarmActivity::class.java).apply {
                    putExtra(NewAlarmActivity.EXTRA_ALARM_ID, alarm.alarmId)
                })
            },
            onDeleteAlarm = { alarm ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Alarm")
                    .setMessage("Are you sure you want to delete this alarm?")
                    .setPositiveButton("Delete") { _, _ -> deleteAlarm(alarm) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.recyclerViewAlarms.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewAlarms.adapter = alarmAdapter
    }

    /** 동기화가 끝난 뒤에 재예약한다 (클라우드에서 받은 알람까지 포함하기 위해). */
    private fun loadAlarmsFromDatabase() {
        lifecycleScope.launch {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            val alarms = withContext(Dispatchers.IO) { syncRepository.getAllAlarms() }
            alarmAdapter.submitList(alarms)

            val allScheduled = AlarmScheduler(applicationContext).rescheduleAll(uid)
            if (!allScheduled) showExactAlarmDialog()

            launch(Dispatchers.IO) { RingtoneCache.prefetchAll(applicationContext, uid) }
        }
    }

    private fun toggleAlarmState(alarm: Alarm, isChecked: Boolean) {
        lifecycleScope.launch {
            // 어댑터의 객체는 오래됐을 수 있으므로 DB에서 다시 읽어 바꾼다.
            val fresh = withContext(Dispatchers.IO) { syncRepository.getLocalAlarm(alarm.alarmId) } ?: return@launch
            val updated = fresh.copy(isEnabled = isChecked)
            withContext(Dispatchers.IO) { syncRepository.updateAlarm(updated) }
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (!AlarmScheduler(applicationContext).schedule(updated, uid)) showExactAlarmDialog()
        }
    }

    private fun deleteAlarm(alarm: Alarm) {
        lifecycleScope.launch {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            AlarmScheduler(applicationContext).cancel(alarm, uid)
            withContext(Dispatchers.IO) { syncRepository.deleteAlarm(alarm) }
            loadAlarmsFromDatabase()
        }
    }

    // ---------- 권한 안내 ----------

    private fun requestAlarmPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            checkFullScreenIntentPermission()
        }
    }

    /** Android 14+: 풀스크린 알림 권한이 꺼져 있으면 설정으로 안내한다. */
    private fun checkFullScreenIntentPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val notificationManager = getSystemService(NotificationManager::class.java)
        if (notificationManager.canUseFullScreenIntent()) return
        AlertDialog.Builder(this)
            .setMessage(R.string.msg_fullscreen_needed)
            .setPositiveButton(R.string.btn_open_settings) { _, _ ->
                openSettings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
            }
            .setNegativeButton(R.string.btn_later, null)
            .show()
    }

    /** Android 12+: 정확한 알람 권한이 없어 예약에 실패했을 때 한 번 안내한다. */
    private fun showExactAlarmDialog() {
        if (exactAlarmDialogShown || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        exactAlarmDialogShown = true
        AlertDialog.Builder(this)
            .setMessage(R.string.msg_exact_alarm_needed)
            .setPositiveButton(R.string.btn_open_settings) { _, _ ->
                openSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            }
            .setNegativeButton(R.string.btn_later, null)
            .show()
    }

    private fun openSettings(action: String) {
        try {
            startActivity(Intent(action, Uri.parse("package:$packageName")))
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }
}
