package com.example.wakequest.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.wakequest.AlarmScheduler
import com.example.wakequest.AppScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 설정 저장소. 게스트는 "wakequest_prefs", 계정은 "wakequest_prefs_<uid>" 파일을 쓴다.
 * 테마 적용(AppCompatDelegate)은 여기서 하지 않는다 → 메인 스레드의 ThemeHelper에서 한다.
 * setter는 로컬에 즉시 저장하고 클라우드 업로드는 백그라운드로 보낸다(화면이 기다리지 않음).
 */
class SettingsRepository private constructor(
    context: Context,
    private val fixedOwnerKey: String?
) {
    /** 현재 로그인 계정(없으면 게스트)의 설정. */
    constructor(context: Context) : this(context, null)

    private val appContext = context.applicationContext
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun ownerUid(): String? =
        if (fixedOwnerKey != null) AlarmScheduler.ownerUid(fixedOwnerKey) else auth.currentUser?.uid

    private fun prefs(): SharedPreferences {
        val uid = ownerUid()
        val name = if (uid.isNullOrEmpty()) "wakequest_prefs" else "wakequest_prefs_$uid"
        return appContext.getSharedPreferences(name, Context.MODE_PRIVATE)
    }

    private fun settingsDoc(uid: String): DocumentReference =
        firestore.collection("users").document(uid).collection("settings").document("main")

    // ---------- 읽기 ----------
    fun isDarkModeEnabled(): Boolean = prefs().getBoolean(KEY_DARK_MODE, false)

    /** (횟수, 분). 횟수 0이면 비상 스누즈 없음. */
    fun getSnoozeConfig(): Pair<Int, Int> =
        Pair(prefs().getInt(KEY_SNOOZE_COUNT, 1), prefs().getInt(KEY_SNOOZE_MINUTES, 5))

    fun getMissionTimeoutMinutes(): Int = prefs().getInt(KEY_TIMEOUT, 10)
    fun getBackupAfterMinutes(): Int = prefs().getInt(KEY_BACKUP_AFTER, 3)
    fun isGradualVolumeEnabled(): Boolean = prefs().getBoolean(KEY_GRADUAL_VOLUME, true)

    // ---------- 쓰기 (메인 스레드에서 호출해도 된다) ----------
    fun setDarkMode(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_DARK_MODE, enabled).putLong(KEY_UPDATED_AT, now()).apply()
        uploadInBackground(mapOf(KEY_DARK_MODE to enabled))
    }

    fun setSnoozeConfig(count: Int, minutes: Int) {
        prefs().edit().putInt(KEY_SNOOZE_COUNT, count).putInt(KEY_SNOOZE_MINUTES, minutes)
            .putLong(KEY_UPDATED_AT, now()).apply()
        uploadInBackground(mapOf(KEY_SNOOZE_COUNT to count, KEY_SNOOZE_MINUTES to minutes))
    }

    fun setMissionTimeout(minutes: Int) {
        prefs().edit().putInt(KEY_TIMEOUT, minutes).putLong(KEY_UPDATED_AT, now()).apply()
        uploadInBackground(mapOf(KEY_TIMEOUT to minutes))
    }

    fun setBackupAfter(minutes: Int) {
        prefs().edit().putInt(KEY_BACKUP_AFTER, minutes).putLong(KEY_UPDATED_AT, now()).apply()
        uploadInBackground(mapOf(KEY_BACKUP_AFTER to minutes))
    }

    fun setGradualVolume(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_GRADUAL_VOLUME, enabled).putLong(KEY_UPDATED_AT, now()).apply()
        uploadInBackground(mapOf(KEY_GRADUAL_VOLUME to enabled))
    }

    /** 클라우드 문서는 merge로만 쓴다 (다른 키를 지우지 않음). updatedAt은 로컬과 같은 값으로 맞춘다. */
    private fun uploadInBackground(values: Map<String, Any>) {
        val uid = ownerUid() ?: return
        val data = values + (KEY_CLOUD_UPDATED_AT to prefs().getLong(KEY_UPDATED_AT, now()))
        AppScope.io.launch {
            try {
                withTimeoutOrNull(AppScope.CLOUD_TIMEOUT_MS) {
                    settingsDoc(uid).set(data, SetOptions.merge()).await()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Cloud setting update failed: ${e.message}", e)
            }
        }
    }

    /**
     * 클라우드가 로컬보다 최신일 때만 로컬에 반영한다.
     * 다크모드 값이 바뀌었으면 true를 돌려준다 → 호출자가 메인 스레드에서 ThemeHelper.apply.
     */
    suspend fun syncCloudSettings(): Boolean {
        val uid = ownerUid() ?: return false
        val doc: DocumentSnapshot? = try {
            withTimeoutOrNull(AppScope.CLOUD_TIMEOUT_MS) { settingsDoc(uid).get().await() }
        } catch (e: Exception) {
            Log.w(TAG, "Cloud settings sync failed: ${e.message}", e)
            null
        }
        if (doc == null || !doc.exists()) return false

        val cloudUpdatedAt = doc.getLong(KEY_CLOUD_UPDATED_AT) ?: 0L
        val localUpdatedAt = prefs().getLong(KEY_UPDATED_AT, 0L)
        if (cloudUpdatedAt <= localUpdatedAt) return false

        val darkBefore = isDarkModeEnabled()
        val (snoozeCount, snoozeMinutes) = getSnoozeConfig()
        prefs().edit()
            .putBoolean(KEY_DARK_MODE, doc.getBoolean(KEY_DARK_MODE) ?: darkBefore)
            .putInt(KEY_SNOOZE_COUNT, doc.getLong(KEY_SNOOZE_COUNT)?.toInt() ?: snoozeCount)
            .putInt(KEY_SNOOZE_MINUTES, doc.getLong(KEY_SNOOZE_MINUTES)?.toInt() ?: snoozeMinutes)
            .putInt(KEY_TIMEOUT, doc.getLong(KEY_TIMEOUT)?.toInt() ?: getMissionTimeoutMinutes())
            .putInt(KEY_BACKUP_AFTER, doc.getLong(KEY_BACKUP_AFTER)?.toInt() ?: getBackupAfterMinutes())
            .putBoolean(KEY_GRADUAL_VOLUME, doc.getBoolean(KEY_GRADUAL_VOLUME) ?: isGradualVolumeEnabled())
            .putLong(KEY_UPDATED_AT, cloudUpdatedAt)
            .apply()
        return darkBefore != isDarkModeEnabled()
    }

    private fun now(): Long = System.currentTimeMillis()

    companion object {
        private const val TAG = "SettingsRepository"
        private const val KEY_DARK_MODE = "DARK_MODE"
        private const val KEY_SNOOZE_COUNT = "SNOOZE_COUNT"
        private const val KEY_SNOOZE_MINUTES = "SNOOZE_MINUTES"
        private const val KEY_TIMEOUT = "MISSION_TIMEOUT_MIN"
        private const val KEY_BACKUP_AFTER = "BACKUP_AFTER_MIN"
        private const val KEY_GRADUAL_VOLUME = "GRADUAL_VOLUME"
        private const val KEY_UPDATED_AT = "SETTINGS_UPDATED_AT"   // 로컬
        private const val KEY_CLOUD_UPDATED_AT = "updatedAt"       // Firestore (v3와 같은 필드)

        /** 울림 시점처럼 "알람 소유자" 기준으로 읽어야 할 때 사용 (ownerKey = "guest" 또는 uid). */
        fun forOwner(context: Context, ownerKey: String): SettingsRepository =
            SettingsRepository(context, ownerKey)
    }
}
