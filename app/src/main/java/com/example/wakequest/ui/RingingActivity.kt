package com.example.wakequest.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityRingingBinding
import com.example.wakequest.mission.MissionCatalog
import com.example.wakequest.mission.MissionType
import com.example.wakequest.ring.AlarmRingService
import com.example.wakequest.ring.RingSession
import com.example.wakequest.ring.RingState
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 울림 화면. 표시와 버튼만 담당하고 소리는 AlarmRingService가 낸다. */
class RingingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRingingBinding
    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            binding.textAlarmTime.text = LocalTime.now().format(TIME_FORMAT)
            clockHandler.postDelayed(this, 15_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        binding = ActivityRingingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 뒤로가기로 알람이 꺼지지 않게 한다. 화면만 내리고 소리는 계속된다 (알림을 누르면 돌아옴).
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                moveTaskToBack(true)
            }
        })

        binding.btnStartMission.setOnClickListener { startMission(useBackup = false) }
        binding.btnBackupMission.setOnClickListener { startMission(useBackup = true) }
        binding.btnEmergencySnooze.setOnClickListener { AlarmRingService.snooze(this) }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RingSession.state.collect { render(it) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        clockHandler.post(clockTick)
    }

    override fun onStop() {
        clockHandler.removeCallbacks(clockTick)
        super.onStop()
    }

    private fun render(state: RingState) {
        if (!state.active) {   // 미션 성공·스누즈·타임아웃으로 끝났거나, 끝난 알람의 알림을 눌러 열린 경우
            finish()
            return
        }
        val date = LocalDate.now().format(DATE_FORMAT)
        binding.textAlarmSubtitle.text = if (state.alarmName.isBlank()) date else "${state.alarmName} • $date"
        binding.textRingingMissionTitle.text = MissionCatalog.displayName(this, state.missionId)

        binding.textVolumeStatus.isVisible = state.gradualVolume && state.volumePercent < 100
        binding.textVolumeStatus.text = getString(R.string.ring_volume_rising, state.volumePercent)

        binding.btnEmergencySnooze.isVisible = state.snoozeLimit > 0
        binding.btnEmergencySnooze.isEnabled = state.snoozesLeft > 0
        binding.btnEmergencySnooze.text = if (state.snoozesLeft > 0) {
            getString(R.string.ring_snooze_left, state.snoozesLeft)
        } else {
            getString(R.string.ring_snooze_none)
        }

        binding.btnBackupMission.isVisible = state.backupAvailable
    }

    /** 알람의 미션 ID로 화면을 고른다. 센서·권한이 없으면 백업 미션으로 대체한다. 소리는 계속 난다. */
    private fun startMission(useBackup: Boolean) {
        val type = MissionCatalog.from(RingSession.state.value.missionId)
        val target = if (useBackup || !MissionCatalog.canRunNow(this, type)) {
            MissionType.MATH.activityClass
        } else {
            type.activityClass
        }
        startActivity(Intent(this, target))
        finish()
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }

    companion object {
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH : mm")
        private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
    }
}
