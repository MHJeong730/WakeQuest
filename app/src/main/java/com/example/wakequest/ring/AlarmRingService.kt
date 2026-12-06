package com.example.wakequest.ring

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentResolver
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
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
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
 * 알람이 울리는 동안 소리·진동·음량 유지·점진 볼륨·백업/제한시간 타이머·울림 화면 띄우기를 맡는 포그라운드 서비스.
 * 화면(울림 화면 → 미션 화면)이 바뀌어도 소리가 끊기지 않도록 소리는 여기서만 재생한다.
 *
 * 울림이 끝나는 경우는 두 가지뿐이다: 미션 성공(ACTION_COMPLETE), 스누즈(ACTION_SNOOZE).
 * 제한 시간이 지나거나 로그아웃해도 끄지 않는다. 서비스·프로세스가 죽으면 다시 울린다.
 */
class AlarmRingService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var sources: List<Uri> = emptyList()
    private var sourceIndex = 0
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var volumeGuard: VolumeGuard? = null
    private var notificationTitle = ""
    private var notificationText = ""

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

    /** 제한 시간이 지나도 알람은 끄지 않는다. 백업 미션을 바로 열고 알림 문구만 바꾼다. */
    private val timeoutRunnable = Runnable {
        Log.w(TAG, "Mission timeout reached; keep ringing and open the backup mission")
        RingSession.update { it.copy(timedOut = true, backupAvailable = true) }
        notificationText = getString(R.string.ring_timed_out)
        refreshNotification()
    }

    /**
     * 울리는 동안 "WATCHDOG_DELAY_MS 뒤에 다시 울림" 예약을 계속 뒤로 미룬다.
     * 프로세스가 죽어 이 Runnable이 멈추면 그 예약이 실행되어 같은 알람이 다시 울린다.
     */
    private val watchdog = object : Runnable {
        override fun run() {
            val state = RingSession.state.value
            if (!state.active) return
            AlarmScheduler(applicationContext).scheduleResume(state.alarmId, state.ownerKey, WATCHDOG_DELAY_MS)
            handler.postDelayed(this, WATCHDOG_REFRESH_MS)
        }
    }

    /** 알람이 끝날 때까지 CPU 잠금을 연장한다 (타이머·음량 유지가 멈추지 않게). */
    private val wakeLockRefresh = object : Runnable {
        override fun run() {
            acquireWakeLock()
            handler.postDelayed(this, WAKE_LOCK_REFRESH_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            // 시스템이 프로세스를 죽였다가 서비스를 다시 살린 경우 (START_STICKY): 끊긴 알람을 곧 다시 울린다.
            resumeAfterRestart()
            if (!RingSession.state.value.active) stopSelf()
            return START_STICKY
        }
        when (intent.action) {
            ACTION_START -> handleStart(intent)
            ACTION_SNOOZE -> handleSnooze()
            ACTION_COMPLETE -> finishRing(missionOverride = intent.getStringExtra(EXTRA_MISSION_OVERRIDE))
        }
        // 울리는 중이 아니면(성공·스누즈·잘못된 요청) 서비스를 내린다.
        if (!RingSession.state.value.active) stopRing()
        return START_STICKY
    }

    private fun resumeAfterRestart() {
        val (ownerKey, alarmId) = RingSession.savedActive(applicationContext) ?: return
        val scheduled = AlarmScheduler(applicationContext).scheduleResume(alarmId, ownerKey, RESUME_DELAY_MS)
        RingSession.clearActive(applicationContext)   // 다시 울리면 handleStart가 새로 저장한다
        Log.w(TAG, "Service restarted without an intent; resume alarm $alarmId ($ownerKey) scheduled=$scheduled")
    }

    private fun handleStart(intent: Intent) {
        ensureChannel()
        val request = RingRequest.from(intent)
        val current = RingSession.state.value

        if (request == null) {
            // startForegroundService로 시작됐으므로 startForeground는 반드시 호출해야 한다.
            startInForeground(buildNotification(getString(R.string.app_name), getString(R.string.notif_ringing_text)))
            return
        }
        if (current.active) {
            // 이미 울리는 알람을 다른 알람이 덮어써서 끄지 않는다. 새 알람은 잠시 뒤 다시 울린다.
            startInForeground(buildNotification(notificationTitle, notificationText))
            val sameAlarm = current.alarmId == request.alarmId && current.ownerKey == request.ownerKey
            if (!sameAlarm) {
                AlarmScheduler(applicationContext)
                    .scheduleResume(request.alarmId, request.ownerKey, DEFER_WHILE_RINGING_MS)
            }
            Log.d(TAG, "Alarm ${request.alarmId} arrived while ${current.alarmId} is ringing (same=$sameAlarm)")
            return
        }

        val settings = SettingsRepository.forOwner(applicationContext, request.ownerKey)
        val gradual = settings.isGradualVolumeEnabled()
        if (!request.isSnooze) RingSession.clearSnoozes(applicationContext, request.ownerKey, request.alarmId)

        stopPlaybackAndTimers()
        RingSession.set(
            RingState(
                active = true,
                alarmId = request.alarmId,
                ownerKey = request.ownerKey,
                syncId = request.syncId,
                alarmName = request.alarmName,
                missionId = request.missionId,
                missionTarget = request.missionTarget,
                missionLevel = request.missionLevel,
                snoozesUsed = RingSession.snoozesUsed(applicationContext, request.ownerKey, request.alarmId),
                snoozeLimit = settings.getSnoozeConfig().first,
                gradualVolume = gradual,
                volumePercent = if (gradual) (RAMP_START_VOLUME * 100).roundToInt() else 100,
                backupAvailable = false,
                timedOut = false,
                startedAtMillis = System.currentTimeMillis(),
                scanCode = request.scanCode
            )
        )
        RingSession.saveActive(applicationContext, request.ownerKey, request.alarmId)
        handler.post(watchdog)

        notificationTitle = request.alarmName.ifBlank { getString(R.string.app_name) }
        notificationText = MissionCatalog.configLabel(this, request.missionId, request.missionTarget)
        startInForeground(buildNotification(notificationTitle, notificationText))

        acquireWakeLock()
        handler.postDelayed(wakeLockRefresh, WAKE_LOCK_REFRESH_MS)
        volumeGuard = VolumeGuard(this).also { it.start() }
        startPlayback(request, gradual)
        if (request.vibrate) startVibration()
        handler.postDelayed(backupRunnable, settings.getBackupAfterMinutes() * 60_000L)
        handler.postDelayed(timeoutRunnable, settings.getMissionTimeoutMinutes() * 60_000L)
        openRingingScreen()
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
        // 스누즈 예약은 안전 예약(watchdog)과 같은 자리를 써서 그것을 대신한다.
        RingSession.saveSnoozesUsed(applicationContext, state.ownerKey, state.alarmId, state.snoozesUsed + 1)
        RingSession.clearActive(applicationContext)
        RingSession.clear()
    }

    /** 미션 성공. 제한 시간이 지난 뒤 성공했으면 기록은 실패(isSuccess=false)로 남긴다. */
    private fun finishRing(missionOverride: String?) {
        val state = RingSession.state.value
        if (!state.active) return
        val durationMs = state.missionDurationMs()
        AlarmScheduler(applicationContext).cancelResume(state.alarmId, state.ownerKey)   // 안전 예약 해제
        RingSession.clearSnoozes(applicationContext, state.ownerKey, state.alarmId)
        RingSession.clearActive(applicationContext)
        RingSession.clear()
        stopRing()
        val appContext = applicationContext
        AppScope.io.launch {
            StatsRepository(appContext).recordWakeup(
                missionType = missionOverride ?: state.missionId,
                isSuccess = !state.timedOut,
                snoozeCount = state.snoozesUsed,
                alarmSyncId = state.syncId,
                ownerKey = state.ownerKey,
                missionDurationMs = durationMs
            )
        }
    }

    // ---------- 울림 화면 ----------

    /**
     * 휴대폰을 쓰는 중이면 시스템은 풀스크린 알림을 헤드업 알림으로만 보여 준다. 그래서 울림 화면을 직접 연다.
     * 백그라운드에서 화면을 여는 것은 "다른 앱 위에 표시" 권한이 있거나 우리 앱 화면이 떠 있을 때만 허용된다.
     * 허용되지 않으면 시스템이 조용히 막고, 지금처럼 헤드업 알림을 눌러 여는 방식이 남는다.
     * 화면이 꺼져 있으면 풀스크린 알림이 화면을 켜고 띄우므로 여기서는 열지 않는다(중복 방지).
     */
    private fun openRingingScreen() {
        val powerManager = getSystemService(PowerManager::class.java)
        if (!powerManager.isInteractive) return
        if (!Settings.canDrawOverlays(this)) {
            Log.i(TAG, "No overlay permission; opening directly works only if our app is on screen")
        }
        try {
            startActivity(ringingScreenIntent())
        } catch (e: Exception) {
            Log.w(TAG, "Could not open the alarm screen directly: ${e.message}")
        }
    }

    private fun ringingScreenIntent(): Intent =
        Intent(this, RingingActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        )

    // ---------- 소리·진동 ----------

    private fun startPlayback(request: RingRequest, gradual: Boolean) {
        // 재생 순서: 받아 둔 파일 → 미리듣기 URL → 앱 기본음(Morning bird) → 기기 기본 알람음 → 기기 기본 벨소리.
        // 실패하면 다음 것으로 넘어가고, 모두 실패하면 진동한다.
        sources = buildList {
            request.ringtoneLocalPath?.let { File(it) }
                ?.takeIf { it.exists() && it.length() > 0 }
                ?.let { add(Uri.fromFile(it)) }
            request.ringtoneUrl?.let { add(Uri.parse(it)) }
            add(bundledDefaultSound())
            RingtoneManager.getActualDefaultRingtoneUri(this@AlarmRingService, RingtoneManager.TYPE_ALARM)
                ?.let { add(it) }
            RingtoneManager.getActualDefaultRingtoneUri(this@AlarmRingService, RingtoneManager.TYPE_RINGTONE)
                ?.let { add(it) }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_ALARM)
            .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
            .build()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, false)   // 알람은 다른 앱 때문에 멈추지 않게 한다.
            .setWakeMode(C.WAKE_MODE_NETWORK)             // 화면이 꺼져도 재생·스트리밍이 멈추지 않게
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

    /** res/raw/morning_bird.ogg — 링톤을 고르지 않은 알람의 기본음 */
    private fun bundledDefaultSound(): Uri = Uri.Builder()
        .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
        .authority(packageName)
        .path(R.raw.morning_bird.toString())
        .build()

    private fun playSource(index: Int) {
        val p = player ?: return
        if (index >= sources.size) {
            Log.w(TAG, "No playable source; vibrating instead")
            p.stop()
            startVibration()   // 진동을 꺼 둔 알람이어도 소리가 전혀 안 나면 진동은 한다
            return
        }
        sourceIndex = index
        p.setMediaItem(MediaItem.fromUri(sources[index]))
        p.prepare()
        p.play()
    }

    private fun startVibration() {
        if (vibrator != null) return
        val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!v.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(longArrayOf(0L, 800L, 600L), 0)
        // "알람" 용도로 진동해야 무음·진동 설정과 상관없이 울린다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(
                effect,
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .build()
            )
        }
        vibrator = v
    }

    private fun stopPlaybackAndTimers() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        vibrator?.cancel()
        vibrator = null
        volumeGuard?.stop()
        volumeGuard = null
    }

    private fun stopRing() {
        stopPlaybackAndTimers()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        val state = RingSession.state.value
        stopPlaybackAndTimers()
        releaseWakeLock()
        if (state.active) {
            // 울리는 중에 서비스가 내려가는 예외 상황: 끄지 않고 곧 다시 울린다.
            AlarmScheduler(applicationContext).scheduleResume(state.alarmId, state.ownerKey, RESUME_DELAY_MS)
            RingSession.clear()
        }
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
        val pendingIntent = PendingIntent.getActivity(
            this, 0, ringingScreenIntent(), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title.ifBlank { getString(R.string.app_name) })
            .setContentText(text.ifBlank { getString(R.string.notif_ringing_text) })
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)   // 화면이 꺼져 있으면 울림 화면을 바로 띄운다
            .build()
    }

    private fun refreshNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(notificationTitle, notificationText))
    }

    private fun startInForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    // ---------- 기타 ----------

    /** 잠금 없이 오래 잡지 않도록 WAKE_LOCK_CHUNK_MS씩 잡고, 울리는 동안 wakeLockRefresh가 연장한다. */
    private fun acquireWakeLock() {
        val lock = wakeLock ?: getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WakeQuest:AlarmRing")
            .apply { setReferenceCounted(false) }
            .also { wakeLock = it }
        lock.acquire(WAKE_LOCK_CHUNK_MS)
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
        val missionTarget: Int,
        val missionLevel: Int,
        val vibrate: Boolean,
        val ringtoneUrl: String?,
        val ringtoneLocalPath: String?,
        val scanCode: String? = null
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
                    missionTarget = intent.getIntExtra(EXTRA_MISSION_TARGET, 0),
                    missionLevel = intent.getIntExtra(EXTRA_MISSION_LEVEL, 1),
                    vibrate = intent.getBooleanExtra(EXTRA_VIBRATE, true),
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
        const val EXTRA_MISSION_TARGET = "EXTRA_MISSION_TARGET"
        const val EXTRA_MISSION_LEVEL = "EXTRA_MISSION_LEVEL"
        const val EXTRA_VIBRATE = "EXTRA_VIBRATE"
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

        const val RESUME_DELAY_MS = 2_000L
        private const val WATCHDOG_DELAY_MS = 60_000L
        private const val WATCHDOG_REFRESH_MS = 20_000L
        private const val DEFER_WHILE_RINGING_MS = 60_000L
        private const val WAKE_LOCK_CHUNK_MS = 10 * 60_000L
        private const val WAKE_LOCK_REFRESH_MS = 5 * 60_000L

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
                .putExtra(EXTRA_MISSION_TARGET, alarm.missionTarget)
                .putExtra(EXTRA_MISSION_LEVEL, alarm.missionLevel)
                .putExtra(EXTRA_VIBRATE, alarm.vibrate)
                .putExtra(EXTRA_RINGTONE_URL, alarm.ringtoneUrl)
                .putExtra(EXTRA_RINGTONE_PATH, alarm.ringtoneLocalPath)
                .putExtra(EXTRA_SCAN_CODE, alarm.scanCode)
            ContextCompat.startForegroundService(context, intent)
        }

        fun snooze(context: Context) {
            sendIfActive(context, Intent(context, AlarmRingService::class.java).setAction(ACTION_SNOOZE))
        }

        /** 미션 성공. missionOverride는 실제로 끝낸 미션 ID (백업 미션이면 "MATH"). */
        fun complete(context: Context, missionOverride: String?) {
            sendIfActive(
                context,
                Intent(context, AlarmRingService::class.java)
                    .setAction(ACTION_COMPLETE)
                    .putExtra(EXTRA_MISSION_OVERRIDE, missionOverride)
            )
        }

        private fun sendIfActive(context: Context, intent: Intent) {
            if (!RingSession.state.value.active) return
            context.startService(intent)
        }
    }
}
