package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.AlarmScheduler
import com.example.wakequest.AlarmTimeCalculator
import com.example.wakequest.AppScope
import com.example.wakequest.R
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.Day
import com.example.wakequest.data.RingtoneCache
import com.example.wakequest.data.SyncRepository
import com.example.wakequest.databinding.ActivityNewAlarmBinding
import com.example.wakequest.mission.MissionCatalog
import com.example.wakequest.mission.MissionHost
import com.example.wakequest.mission.MissionType
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NewAlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewAlarmBinding
    private val selectedDays = mutableSetOf<Day>()
    private var selectedMissionId: String = MissionType.SHAKE.id
    private var previousMissionId: String = MissionType.SHAKE.id
    private var selectedScanCode: String? = null
    private var selectedMissionTarget: Int = 0      // 0 = 미션 기본값
    private var selectedMissionLevel: Int = 1
    private var selectedRingtoneName: String? = null
    private var selectedRingtoneUrl: String? = null

    private var editingAlarmId: Int = -1
    private var loadedAlarm: Alarm? = null   // 수정 모드에서 DB에서 읽은 원본

    private val scanRegisterLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedScanCode = result.data?.getStringExtra("EXTRA_SCAN_CODE")
            showSelectedMission()
        } else {
            selectedMissionId = previousMissionId
            showSelectedMission()
        }
    }

    private val chooseMissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            val newMissionId = data.getStringExtra(ChooseMissionActivity.EXTRA_MISSION_ID) ?: MissionType.SHAKE.id
            if (newMissionId == MissionType.SCAN.id) {
                previousMissionId = selectedMissionId
                selectedMissionId = newMissionId
                scanRegisterLauncher.launch(Intent(this, ScanRegisterActivity::class.java))
            } else {
                selectedMissionId = newMissionId
                selectedMissionTarget = data.getIntExtra(MissionHost.EXTRA_TARGET, 0)
                selectedMissionLevel = data.getIntExtra(MissionHost.EXTRA_LEVEL, 1)
                selectedScanCode = null
                showSelectedMission()
            }
        }
    }

    private val searchRingtoneLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val ringtoneName = result.data?.getStringExtra("EXTRA_RINGTONE_NAME")
            val ringtoneUrl = result.data?.getStringExtra("EXTRA_RINGTONE_URL")
            if (ringtoneName != null) {
                selectedRingtoneName = ringtoneName
                selectedRingtoneUrl = ringtoneUrl
                showSelectedRingtone()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewAlarmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editingAlarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)

        binding.btnCancel.setOnClickListener { finish() }
        setupDayToggles()
        binding.timePicker.setOnTimeChangedListener { _, _, _ -> updateRemainingTime() }
        binding.btnSave.setOnClickListener { saveAlarm() }
        binding.boxRingtone.setOnClickListener {
            searchRingtoneLauncher.launch(Intent(this, SearchRingtoneActivity::class.java))
        }
        binding.badgeMission.setOnClickListener {
            chooseMissionLauncher.launch(
                Intent(this, ChooseMissionActivity::class.java)
                    .putExtra(ChooseMissionActivity.EXTRA_MISSION_ID, selectedMissionId)
                    .putExtra(MissionHost.EXTRA_TARGET, selectedMissionTarget)
                    .putExtra(MissionHost.EXTRA_LEVEL, selectedMissionLevel)
            )
        }

        showSelectedRingtone()
        showSelectedMission()
        updateRemainingTime()

        if (editingAlarmId != -1) {
            // 기존 값을 다 읽기 전에 저장을 누르면 새 알람으로 저장되는 것을 막는다.
            binding.btnSave.isEnabled = false
            loadExistingAlarm(editingAlarmId)
        }
    }

    private fun saveAlarm() {
        val hour24 = binding.timePicker.hour
        val minute = binding.timePicker.minute
        val alarmName = binding.editAlarmName.text.toString().ifEmpty { "Alarm" }
        val base = loadedAlarm
        val ringtoneChanged = base != null && base.ringtoneUrl != selectedRingtoneUrl

        val alarmToSave = (base ?: Alarm(
            alarmName = alarmName, hour = hour24, minute = minute,
            isPm = hour24 >= 12, missionType = selectedMissionId
        )).copy(
            alarmName = alarmName,
            hour = hour24,
            minute = minute,
            isPm = hour24 >= 12,
            repeatDays = selectedDays.toSet(),
            missionType = selectedMissionId,
            missionTarget = selectedMissionTarget,
            missionLevel = selectedMissionLevel,
            scanCode = if (selectedMissionId == MissionType.SCAN.id) selectedScanCode else null,
            vibrate = binding.switchVibrate.isChecked,
            ringtoneName = selectedRingtoneName,
            ringtoneUrl = selectedRingtoneUrl,
            ringtoneLocalPath = if (base == null || ringtoneChanged) null else base.ringtoneLocalPath,
            isEnabled = true
        )
        val remainingText = AlarmTimeCalculator.formatRemainingTime(
            AlarmTimeCalculator.calculateNextAlarmTime(hour24, minute, alarmToSave.repeatDays)
        )
        binding.btnSave.isEnabled = false
        val appContext = applicationContext

        lifecycleScope.launch {
            val repository = SyncRepository(appContext)
            val saved = withContext(Dispatchers.IO) {
                if (base != null) {
                    if (ringtoneChanged) RingtoneCache.deleteFile(base.ringtoneLocalPath)
                    repository.updateAlarm(alarmToSave)
                    alarmToSave
                } else {
                    repository.addAlarm(alarmToSave)   // 실제 alarmId가 들어간 객체
                }
            }
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            val scheduled = AlarmScheduler(appContext).schedule(saved, uid)
            AppScope.io.launch { RingtoneCache.ensureCached(appContext, uid, saved) }

            val message = if (scheduled) remainingText else getString(R.string.msg_exact_alarm_needed)
            Toast.makeText(this@NewAlarmActivity, message, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun showSelectedMission() {
        binding.textSelectedMission.text =
            "${MissionCatalog.configLabel(this, selectedMissionId, selectedMissionTarget)} >"
        binding.textSelectedMission.isSelected = true
    }

    /** 링톤을 고르지 않았으면 앱 기본음 "Morning bird"가 울린다. */
    private fun showSelectedRingtone() {
        val name = selectedRingtoneName ?: getString(R.string.ringtone_default)
        binding.textSelectedRingtone.text = "$name >"
        binding.textSelectedRingtone.isSelected = true
    }

    private fun updateRemainingTime() {
        val targetTime = AlarmTimeCalculator.calculateNextAlarmTime(
            binding.timePicker.hour,
            binding.timePicker.minute,
            selectedDays
        )
        binding.textRemainingTime.text = AlarmTimeCalculator.formatRemainingTime(targetTime)
    }

    private fun dayViews(): Map<TextView, Day> = mapOf(
        binding.mon to Day.MONDAY,
        binding.tue to Day.TUESDAY,
        binding.wed to Day.WEDNESDAY,
        binding.thu to Day.THURSDAY,
        binding.fri to Day.FRIDAY,
        binding.sat to Day.SATURDAY,
        binding.sun to Day.SUNDAY
    )

    private fun setupDayToggles() {
        dayViews().forEach { (textView, day) ->
            textView.setOnClickListener {
                if (selectedDays.contains(day)) {
                    selectedDays.remove(day)
                    textView.isSelected = false
                } else {
                    selectedDays.add(day)
                    textView.isSelected = true
                }
                updateRemainingTime()
            }
        }
    }

    private fun refreshDayChipsUI() {
        dayViews().forEach { (textView, day) -> textView.isSelected = selectedDays.contains(day) }
    }

    /** 동기화 없이 로컬 DB에서 읽는다. */
    private fun loadExistingAlarm(alarmId: Int) {
        lifecycleScope.launch {
            val alarm = withContext(Dispatchers.IO) {
                SyncRepository(applicationContext).getLocalAlarm(alarmId)
            }
            if (alarm == null) {
                finish()
                return@launch
            }
            loadedAlarm = alarm
            binding.editAlarmName.setText(alarm.alarmName)
            binding.timePicker.hour = alarm.hour
            binding.timePicker.minute = alarm.minute
            binding.switchVibrate.isChecked = alarm.vibrate
            selectedMissionId = alarm.missionType
            previousMissionId = alarm.missionType
            selectedMissionTarget = alarm.missionTarget
            selectedMissionLevel = alarm.missionLevel
            selectedScanCode = alarm.scanCode
            selectedRingtoneName = alarm.ringtoneName
            selectedRingtoneUrl = alarm.ringtoneUrl
            selectedDays.clear()
            selectedDays.addAll(alarm.repeatDays)
            refreshDayChipsUI()
            showSelectedRingtone()
            showSelectedMission()
            updateRemainingTime()
            binding.btnSave.isEnabled = true
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "EXTRA_ALARM_ID"
    }
}
