package com.example.wakequest.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.AlarmScheduler
import com.example.wakequest.AlarmTimeCalculator
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.data.AppDatabase
import com.example.wakequest.data.StatsCalculator
import com.example.wakequest.data.StatsRepository
import com.example.wakequest.data.WakeRecord
import com.example.wakequest.databinding.ActivitySuccessBinding
import com.example.wakequest.ring.AlarmRingService
import com.example.wakequest.ring.RingSession
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 미션 성공 화면: 이번 미션 시간, 연속 기상 일수, 다음 알람을 실제 데이터로 보여 준다. */
class SuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySuccessBinding
    private var missionMs = -1L          // -1: 울리던 알람 없이 열림
    private var ownerKey = AlarmScheduler.OWNER_GUEST
    private var timedOut = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        turnOnScreenAndShowOnLock()
        binding = ActivitySuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            // complete()가 세션을 비우기 전에 필요한 값을 읽어 둔다.
            val ring = RingSession.state.value
            if (ring.active) {
                missionMs = ring.missionDurationMs()
                ownerKey = ring.ownerKey
                timedOut = ring.timedOut
            } else {
                ownerKey = AlarmScheduler.ownerKey(FirebaseAuth.getInstance().currentUser?.uid)
            }
            // 미션 성공 → 울림 서비스가 소리를 끄고 기록한다. (울리는 알람이 없으면 아무것도 하지 않음)
            AlarmRingService.complete(this, intent.getStringExtra(EXTRA_COMPLETED_MISSION))
        } else {
            missionMs = savedInstanceState.getLong(KEY_MISSION_MS, -1L)
            ownerKey = savedInstanceState.getString(KEY_OWNER) ?: AlarmScheduler.OWNER_GUEST
            timedOut = savedInstanceState.getBoolean(KEY_TIMED_OUT)
        }

        binding.textMissionTimeValue.text = formatDuration(missionMs)
        loadStreakAndNextAlarm()

        binding.btnDone.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_MISSION_MS, missionMs)
        outState.putString(KEY_OWNER, ownerKey)
        outState.putBoolean(KEY_TIMED_OUT, timedOut)
    }

    private fun loadStreakAndNextAlarm() {
        val uid = AlarmScheduler.ownerUid(ownerKey)
        val includeThisWakeup = missionMs >= 0L
        lifecycleScope.launch {
            val (streak, next) = withContext(Dispatchers.IO) {
                val now = ZonedDateTime.now()
                val records = StatsRepository(applicationContext).getLocalRecords(uid).toMutableList()
                // 이번 기록은 서비스가 막 저장하는 중일 수 있어 임시로 더해 계산한다 (날짜 단위라 중복돼도 같다).
                if (includeThisWakeup) {
                    records += WakeRecord(wakeTimeMillis = now.toInstant().toEpochMilli(), isSuccess = !timedOut)
                }
                val streakDays = StatsCalculator.calculate(records, now).streakDays
                val nextAlarm = AppDatabase.getDatabase(applicationContext, uid).alarmDao().getAllAlarm()
                    .filter { it.isEnabled }
                    .map { AlarmTimeCalculator.calculateNextAlarmTime(it.hour, it.minute, it.repeatDays, now) }
                    .minOrNull()
                streakDays to nextAlarm
            }
            binding.textStreakValue.text = resources.getQuantityString(R.plurals.success_streak_days, streak, streak)
            binding.textNextAlarmValue.text = formatNextAlarm(next)
        }
    }

    private fun formatDuration(ms: Long): String {
        if (ms < 0L) return getString(R.string.stats_none)
        val totalSeconds = ms / 1000
        return String.format(Locale.US, "%d:%02d", totalSeconds / 60, totalSeconds % 60)
    }

    private fun formatNextAlarm(next: ZonedDateTime?): String {
        if (next == null) return getString(R.string.success_no_next_alarm)
        val today = LocalDate.now(next.zone)
        val time = next.format(TIME_FORMAT)
        return when (next.toLocalDate()) {
            today -> time
            today.plusDays(1) -> getString(R.string.success_tomorrow, time)
            else -> next.format(DAY_TIME_FORMAT)
        }
    }

    companion object {
        const val EXTRA_COMPLETED_MISSION = "EXTRA_COMPLETED_MISSION"
        private const val KEY_MISSION_MS = "mission_ms"
        private const val KEY_OWNER = "owner"
        private const val KEY_TIMED_OUT = "timed_out"
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val DAY_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.ENGLISH)
    }
}
