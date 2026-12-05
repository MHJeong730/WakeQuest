package com.example.wakequest.ring

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.math.ceil

/**
 * 알람이 울리는 동안 알람 음량(STREAM_ALARM)을 최대치의 minFraction 이상으로 유지한다.
 * 볼륨 키·빠른 설정의 음량 바·다른 앱이 내려도 CHECK_INTERVAL_MS 안에 다시 올린다.
 * 울림이 끝나면(성공·스누즈) 원래 음량으로 되돌린다.
 */
class VolumeGuard(context: Context, private val minFraction: Float = DEFAULT_MIN_FRACTION) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var originalVolume = -1
    private val minVolume: Int by lazy {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        ceil(max * minFraction).toInt().coerceIn(1, max)
    }

    private val check = object : Runnable {
        override fun run() {
            enforce()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    fun start() {
        if (originalVolume == -1) originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        handler.removeCallbacks(check)
        handler.post(check)
    }

    fun stop() {
        handler.removeCallbacks(check)
        if (originalVolume >= 0) {
            try {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
            } catch (e: SecurityException) {
                Log.w(TAG, "Could not restore alarm volume: ${e.message}")
            }
        }
        originalVolume = -1
    }

    private fun enforce() {
        try {
            if (audioManager.isStreamMute(AudioManager.STREAM_ALARM)) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_UNMUTE, 0)
            }
            if (audioManager.getStreamVolume(AudioManager.STREAM_ALARM) < minVolume) {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, minVolume, 0)
            }
        } catch (e: SecurityException) {
            // 방해 금지 모드 정책 등으로 막히는 기기가 있다. 알람은 계속 울린다.
            Log.w(TAG, "Could not enforce alarm volume: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "VolumeGuard"
        const val DEFAULT_MIN_FRACTION = 0.8f
        private const val CHECK_INTERVAL_MS = 300L
    }
}
