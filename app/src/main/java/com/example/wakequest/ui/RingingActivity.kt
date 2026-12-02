package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.example.wakequest.data.AppDatabase
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.databinding.ActivityRingingBinding
import com.example.wakequest.mission.BackupMissionTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class RingingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRingingBinding
    private var exoPlayer: ExoPlayer? = null
    
    private var alarmId: Int = -1
    private var ownerKey: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Show over lockscreen and turn screen on
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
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

        binding = ActivityRingingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        alarmId = intent.getIntExtra("EXTRA_ALARM_ID", -1)
        ownerKey = intent.getStringExtra("EXTRA_OWNER_KEY")
        
        if (alarmId != -1 && ownerKey != null) {
            loadAlarmDetails()
        }

        binding.btnStartMission.setOnClickListener {
            // Temporary routing to specific mission based on string
            val missionName = binding.textRingingMissionTitle.text.toString()
            val intent = when {
                missionName.contains("Walk", ignoreCase = true) -> Intent(this, WalkMissionExecutionActivity::class.java)
                missionName.contains("Light", ignoreCase = true) -> Intent(this, LightMissionExecutionActivity::class.java)
                missionName.contains("Flip", ignoreCase = true) -> Intent(this, FlipMissionExecutionActivity::class.java)
                missionName.contains("Scan", ignoreCase = true) -> Intent(this, ScanMissionExecutionActivity::class.java)
                else -> Intent(this, ShakeMissionExecutionActivity::class.java)
            }
            startActivity(intent)
            finish() // Close ringing screen
        }
        
        binding.btnEmergencySnooze.setOnClickListener {
            // TODO: Implement Snooze logic in AlarmScheduler
            BackupMissionTimer.cancel()
            exoPlayer?.stop()
            finish() 
        }
    }

    private fun loadAlarmDetails() {
        lifecycleScope.launch(Dispatchers.IO) {
            val ownerUidOrNull = if (ownerKey == "guest") null else ownerKey
            val db = AppDatabase.getDatabase(applicationContext, ownerUidOrNull)
            val alarm = db.alarmDao().getAlarmById(alarmId)
            
            if (alarm != null) {
                withContext(Dispatchers.Main) {
                    val now = LocalDateTime.now()
                    val formatter = DateTimeFormatter.ofPattern("HH : mm")
                    binding.textAlarmTime.text = now.format(formatter)
                    
                    binding.textAlarmSubtitle.text = alarm.alarmName.ifEmpty { "WakeQuest Alarm" }
                    
                    // Map mission type to readable text (matching ChooseMissionActivity options)
                    binding.textRingingMissionTitle.text = when(alarm.missionType) {
                        "SHAKE" -> "Shake phone"
                        "WALK" -> "Walk steps"
                        "LIGHT" -> "Catch the light"
                        "FLIP" -> "Flip face-down"
                        "SCAN" -> "Scan a code"
                        else -> alarm.missionType
                    }

                    // Play Ringtone
                    playRingtone(alarm.ringtoneUrl)

                    val backupMinutes = SettingsRepository(applicationContext).getBackupAfterMinutes()
                    BackupMissionTimer.onMissionCompleted = {
                        exoPlayer?.stop()
                        finish()
                    }
                    BackupMissionTimer.start(applicationContext, alarmId, backupMinutes)
                }
            }
        }
    }

    private fun playRingtone(url: String?) {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_ALARM)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, false)
            .build()
            
        exoPlayer?.apply {
            repeatMode = ExoPlayer.REPEAT_MODE_ALL
            val mediaItem = if (url != null) {
                MediaItem.fromUri(url)
            } else {
                // Fallback to default alarm sound
                val defaultUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                MediaItem.fromUri(defaultUri)
            }
            setMediaItem(mediaItem)
            prepare()
            play()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        BackupMissionTimer.onMissionCompleted = null
        exoPlayer?.release()
        exoPlayer = null
    }
}