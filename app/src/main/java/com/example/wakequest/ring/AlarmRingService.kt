package com.example.wakequest.ring

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.wakequest.AlarmScheduler
import com.example.wakequest.AppScope
import com.example.wakequest.R
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.data.StatsRepository
import com.example.wakequest.mission.MissionCatalog
import com.example.wakequest.ui.RingingActivity
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * 알람이 울리는 동안 소리·진동·점진 볼륨·백업/타임아웃 타이머·풀스크린 알림을 맡는 포그라운드 서비스.
 * 화면(울림 화면 → 미션 화면)이 바뀌어도 소리가 끊기지 않도록 소리는 여기서만 재생한다.
 */
class AlarmRingService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var sources: List<Uri> = emptyList()
    private var sourceIndex = 0
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val rampRunnable = object : Runnable {
        override fun run() {
            val p = player ?: return
            val step = (1f - RAMP_START_VOLUME) / (RAMP_DURATION_MS / RAMP_STEP_MS)
            val next = (p.volume + step).coerceAtMost(1f)
            p.volume = next
            RingSession.update { it.copy(volumePercent = (next * 100).roundToInt()) }
            if (next < 1f) handler.postDelayed(this, RAMP_STEP_MS)
        }
    }

    private val backupRunnable = Runnable {
        RingSession.update { it.copy(backupAvailable = true) }
    }

    private val timeoutRunnable = Runnable {
        Log.w(TAG, "Mission timeout reached; stopping alarm")
        finishRing(success = false, missionOverride = null)
        notifyTimeout()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent != null) {
            when (intent.action) {
                ACTION_START -> handleStart(intent)
                ACTION_SNOOZE -> handleSnooze()
                ACTION_COMPLETE -> finishRing(
                    success = true,
                    missionOverride = intent.getStringExtra(EXTRA_MISSION_OVERRIDE)
                )
                ACTION_STOP_FOR_OWNER -> handleStopForOwner(intent.getStringExtra(AlarmScheduler.EXTRA_OWNER_KEY))
            }
        }
        // 울리는 중이 아니면(종료·스누즈·잘못된 요청) 서비스를 내린다.
        if (!RingSession.state.value.active) stopRing()
        return START_NOT_STICKY
    }

    private fun handleStopForOwner(ownerKey: String?) {
        val state = RingSession.state.value
        if (state.active && state.ownerKey == ownerKey) {
            RingSession.clearSnoozes(applicationContext, state.ownerKey, state.alarmId)
            RingSession.clear()
        }
    }

    private fun handleStart(intent: Intent) {
        ensureChannel()
        val request = RingRequest.from(intent)
        if (request == null) {
            // startForegroundService로 시작됐으므로 startForeground는 반드시 호출해야 한다. 바로 내려간다.
            startInForeground(buildNotification(getString(R.string.app_name), getString(R.string.notif_ringing_text)))
            return
        }

        val settings = SettingsRepository.forOwner(applicationContext, request.ownerKey)
        val gradual = settings.isGradualVolumeEnabled()
        val timeoutMinutes = settings.getMissionTimeoutMinutes()
        if (!request.isSnooze) RingSession.clearSnoozes(applicationContext, request.ownerKey, request.alarmId)

        stopPlaybackAndTimers()   // 다른 알람이 울리고 있었다면 교체한다.
        RingSession.set(
            RingState(
                active = true,
                alarmId = request.alarmId,
                ownerKey = request.ownerKey,
                syncId = request.syncId,
                alarmName = request.alarmName,
                missionId = request.missionId,
                snoozesUsed = RingSession.snoozesUsed(applicationContext, request.ownerKey, request.alarmId),
                snoozeLimit = settings.getSnoozeConfig().first,
                gradualVolume = gradual,
                volumePercent = if (gradual) (RAMP_START_VOLUME * 100).roundToInt() else 100,
                backupAvailable = false,
                scanCode = request.scanCode
            )
        )

        val title = request.alarmName.ifBlank { getString(R.string.app_name) }
        startInForeground(buildNotification(title, MissionCatalog.displayName(this, request.missionId)))
        acquireWakeLock(timeoutMinutes * 60_000L + 60_000L)
        startPlayback(request, gradual)
        handler.postDelayed(backupRunnable, settings.getBackupAfterMinutes() * 60_000L)
        handler.postDelayed(timeoutRunnable, timeoutMinutes * 60_000L)
        Log.d(TAG, "Ringing alarm ${request.alarmId} (${request.ownerKey}), snooze=${request.isSnooze}")
    }

    private fun handleSnooze() {
        val state = RingSession.state.value
        if (!state.active || state.snoozesLeft <= 0) return
        val minutes = SettingsRepository.forOwner(applicationContext, state.ownerKey)
            .getSnoozeConfig().second.coerceAtLeast(1)
        if (!AlarmScheduler(applicationContext).scheduleSnooze(state.alarmId, state.ownerKey, minutes)) {
            Log.w(TAG, "Snooze could not be scheduled; keep ringing")   // 예약 실패 시 알람을 끄지 않는다.
            return
        }
        RingSession.saveSnoozesUsed(applicationContext, state.ownerKey, state.alarmId, state.snoozesUsed + 1)
        RingSession.clear()
    }

    /** 미션 성공(success=true) 또는 타임아웃(false). 기록을 남기고 울림을 끝낸다. */
    private fun finishRing(success: Boolean, missionOverride: String?) {
        val state = RingSession.state.value
        if (!state.active) return
        RingSession.clearSnoozes(applicationContext, state.ownerKey, state.alarmId)
        RingSession.clear()
        stopRing()
        val appContext = applicationContext
        AppScope.io.launch {
            StatsRepository(appContext).recordWakeup(
                missionType = missionOverride ?: state.missionId,
                isSuccess = success,
                snoozeCount = state.snoozesUsed,
                alarmSyncId = state.syncId,
                ownerKey = state.ownerKey
            )
        }
    }

    // ---------- 소리 ----------

    private fun startPlayback(request: RingRequest, gradual: Boolean) {
        // 재생 순서: 받아 둔 파일 → 미리듣기 URL → 기본 알람음 → 기본 벨소리. 실패하면 다음 것으로 넘어간다.
        sources = buildList {
            request.ringtoneLocalPath?.let { File(it) }
                ?.takeIf { it.exists() && it.length() > 0 }
                ?.let { add(Uri.fromFile(it)) }
            request.ringtoneUrl?.let { add(Uri.parse(it)) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_ALARM)
            .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
            .build()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, false)   // 알람은 다른 앱 때문에 멈추지 않게 한다.
            .build()
            .also { p ->
                p.repeatMode = Player.REPEAT_MODE_ALL
                p.volume = if (gradual) RAMP_START_VOLUME else 1f
                p.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        Log.w(TAG, "Playback failed (${error.errorCodeName}) for ${sources.getOrNull(sourceIndex)}")
                        playSource(sourceIndex + 1)
                    }
                })
            }
        playSource(0)
        if (gradual) handler.postDelayed(rampRunnable, RAMP_STEP_MS)
    }

    private fun playSource(index: Int) {
        val p = player ?: return
        if (index >= sources.size) {
            Log.w(TAG, "No playable source; vibrating instead")
            p.stop()
            startVibration()
            return
        }
        sourceIndex = index
        p.setMediaItem(MediaItem.fromUri(sources[index]))
        p.prepare()
        p.play()
    }

    private fun startVibration() {
        val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 800L, 600L), 0))
        vibrator = v
    }

    private fun stopPlaybackAndTimers() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        vibrator?.cancel()
        vibrator = null
    }

    private fun stopRing() {
        stopPlaybackAndTimers()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopPlaybackAndTimers()
        releaseWakeLock()
        if (RingSession.state.value.active) RingSession.clear()
        super.onDestroy()
    }

    // ---------- 알림 ----------

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, getString(R.string.notif_channel_alarms), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setSound(null, null)   // 소리는 서비스가 직접 낸다 (이중 재생 방지)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(title: String, text: String): Notification {
        val ringingIntent = Intent(this, RingingActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, ringingIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)   // 화면이 꺼져 있으면 울림 화면을 바로 띄운다
            .build()
    }

    private fun startInForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun notifyTimeout() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(getString(R.string.notif_timeout_title))
            .setContentText(getString(R.string.notif_timeout_text))
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(TIMEOUT_NOTIFICATION_ID, notification)
    }

    // ---------- 기타 ----------

    private fun acquireWakeLock(timeoutMs: Long) {
        releaseWakeLock()
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WakeQuest:AlarmRing").apply {
            setReferenceCounted(false)
            acquire(timeoutMs)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    /** 수신기가 넘겨 준 알람 정보 (서비스에서 DB를 다시 읽지 않고 바로 알림을 띄우기 위해). */
    private data class RingRequest(
        val alarmId: Int,
        val ownerKey: String,
        val isSnooze: Boolean,
        val syncId: String,
        val alarmName: String,
        val missionId: String,
        val ringtoneUrl: String?,
        val ringtoneLocalPath: String?,
        val scanCode: String?
    ) {
        companion object {
            fun from(intent: Intent): RingRequest? {
                val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
                if (alarmId == -1) return null
                return RingRequest(
                    alarmId = alarmId,
                    ownerKey = intent.getStringExtra(AlarmScheduler.EXTRA_OWNER_KEY) ?: AlarmScheduler.OWNER_GUEST,
                    isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false),
                    syncId = intent.getStringExtra(EXTRA_SYNC_ID).orEmpty(),
                    alarmName = intent.getStringExtra(EXTRA_ALARM_NAME).orEmpty(),
                    missionId = intent.getStringExtra(EXTRA_MISSION_ID) ?: "SHAKE",
                    ringtoneUrl = intent.getStringExtra(EXTRA_RINGTONE_URL),
                    ringtoneLocalPath = intent.getStringExtra(EXTRA_RINGTONE_PATH),
                    scanCode = intent.getStringExtra(EXTRA_SCAN_CODE)
                )
            }
        }
    }

    companion object {
        private const val TAG = "AlarmRingService"

        const val ACTION_START = "com.example.wakequest.ring.START"
        const val ACTION_SNOOZE = "com.example.wakequest.ring.SNOOZE"
        const val ACTION_COMPLETE = "com.example.wakequest.ring.COMPLETE"
        const val ACTION_STOP_FOR_OWNER = "com.example.wakequest.ring.STOP_FOR_OWNER"

        const val EXTRA_SYNC_ID = "EXTRA_SYNC_ID"
        const val EXTRA_ALARM_NAME = "EXTRA_ALARM_NAME"
        const val EXTRA_MISSION_ID = "EXTRA_MISSION_ID"
        const val EXTRA_RINGTONE_URL = "EXTRA_RINGTONE_URL"
        const val EXTRA_RINGTONE_PATH = "EXTRA_RINGTONE_PATH"
        const val EXTRA_SCAN_CODE = "EXTRA_SCAN_CODE"
        const val EXTRA_MISSION_OVERRIDE = "EXTRA_MISSION_OVERRIDE"

        private const val CHANNEL_ID = "wakequest_alarm"
        private const val NOTIFICATION_ID = 4201
        private const val TIMEOUT_NOTIFICATION_ID = 4202

        private const val RAMP_START_VOLUME = 0.1f
        private const val RAMP_STEP_MS = 1_000L
        private const val RAMP_DURATION_MS = 30_000L

        /** AlarmReceiver에서 호출: 포그라운드 서비스로 울림을 시작한다. */
        fun start(context: Context, alarm: Alarm, ownerKey: String, isSnooze: Boolean) {
            val intent = Intent(context, AlarmRingService::class.java)
                .setAction(ACTION_START)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.alarmId)
                .putExtra(AlarmScheduler.EXTRA_OWNER_KEY, ownerKey)
                .putExtra(AlarmScheduler.EXTRA_IS_SNOOZE, isSnooze)
                .putExtra(EXTRA_SYNC_ID, alarm.syncId)
                .putExtra(EXTRA_ALARM_NAME, alarm.alarmName)
                .putExtra(EXTRA_MISSION_ID, alarm.missionType)
                .putExtra(EXTRA_RINGTONE_URL, alarm.ringtoneUrl)
                .putExtra(EXTRA_RINGTONE_PATH, alarm.ringtoneLocalPath)
                .putExtra(EXTRA_SCAN_CODE, alarm.scanCode)
            ContextCompat.startForegroundService(context, intent)
        }

        fun snooze(context: Context) {
            sendIfActive(context, Intent(context, AlarmRingService::class.java).setAction(ACTION_SNOOZE))
        }

        /** 미션 성공. missionOverride는 백업 미션으로 끝냈을 때 "MATH". */
        fun complete(context: Context, missionOverride: String?) {
            sendIfActive(
                context,
                Intent(context, AlarmRingService::class.java)
                    .setAction(ACTION_COMPLETE)
                    .putExtra(EXTRA_MISSION_OVERRIDE, missionOverride)
            )
        }

        /** 로그아웃 시 그 계정의 알람이 울리고 있으면 끈다. */
        fun stopForOwner(context: Context, ownerKey: String) {
            sendIfActive(
                context,
                Intent(context, AlarmRingService::class.java)
                    .setAction(ACTION_STOP_FOR_OWNER)
                    .putExtra(AlarmScheduler.EXTRA_OWNER_KEY, ownerKey)
            )
        }

        private fun sendIfActive(context: Context, intent: Intent) {
            if (!RingSession.state.value.active) return
            context.startService(intent)
        }
    }
}
