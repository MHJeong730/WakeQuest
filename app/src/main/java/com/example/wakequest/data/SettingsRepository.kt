package com.example.wakequest.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class SettingsRepository(private val context: Context) {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun getPrefs(): SharedPreferences {
        val uid = auth.currentUser?.uid
        val prefName = if (uid.isNullOrEmpty()) "wakequest_prefs" else "wakequest_prefs_$uid"
        return context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
    }

    fun isDarkModeEnabled(): Boolean {
        return getPrefs().getBoolean("DARK_MODE", false)
    }

    fun getSnoozeConfig(): Pair<Int, Int> {
        val count = getPrefs().getInt("SNOOZE_COUNT", 1)
        val minutes = getPrefs().getInt("SNOOZE_MINUTES", 5)
        return Pair(count, minutes)
    }

    fun getMissionTimeoutMinutes(): Int {
        return getPrefs().getInt("MISSION_TIMEOUT_MIN", 10)
    }

    fun getBackupAfterMinutes(): Int {
        return getPrefs().getInt("BACKUP_AFTER_MIN", 3)
    }

    fun isGradualVolumeEnabled(): Boolean {
        return getPrefs().getBoolean("GRADUAL_VOLUME", true)
    }

    suspend fun setDarkModeEnabled(enabled: Boolean) {
        getPrefs().edit().putBoolean("DARK_MODE", enabled).apply()

        if (enabled) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        updateCloudSetting("DARK_MODE", enabled)
    }

    suspend fun setSnoozeConfig(count: Int, minutes: Int) {
        getPrefs().edit().putInt("SNOOZE_COUNT", count).putInt("SNOOZE_MINUTES", minutes).apply()
        updateCloudSetting("SNOOZE_COUNT", count)
        updateCloudSetting("SNOOZE_MINUTES", minutes)
    }

    suspend fun setMissionTimeout(minutes: Int) {
        getPrefs().edit().putInt("MISSION_TIMEOUT_MIN", minutes).apply()
        updateCloudSetting("MISSION_TIMEOUT_MIN", minutes)
    }

    suspend fun setBackupAfter(minutes: Int) {
        getPrefs().edit().putInt("BACKUP_AFTER_MIN", minutes).apply()
        updateCloudSetting("BACKUP_AFTER_MIN", minutes)
    }

    suspend fun setGradualVolume(enabled: Boolean) {
        getPrefs().edit().putBoolean("GRADUAL_VOLUME", enabled).apply()
        updateCloudSetting("GRADUAL_VOLUME", enabled)
    }

    private suspend fun updateCloudSetting(key: String, value: Any) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val data = mapOf(key to value, "updatedAt" to System.currentTimeMillis())
            firestore.collection("users").document(uid).collection("settings").document("main")
                .set(data, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w("SettingsRepository", "Cloud setting update failed: ${e.message}", e)
        }
    }

    suspend fun syncCloudSettings() {
        val uid = auth.currentUser?.uid ?: return
        try {
            val doc = firestore.collection("users").document(uid).collection("settings").document("main").get().await()
            if (doc.exists()) {
                val isDark = doc.getBoolean("DARK_MODE") ?: false
                val snoozeCount = doc.getLong("SNOOZE_COUNT")?.toInt() ?: 1
                val snoozeMin = doc.getLong("SNOOZE_MINUTES")?.toInt() ?: 5
                val timeoutMin = doc.getLong("MISSION_TIMEOUT_MIN")?.toInt() ?: 10
                val backupMin = doc.getLong("BACKUP_AFTER_MIN")?.toInt() ?: 3
                val gradualVol = doc.getBoolean("GRADUAL_VOLUME") ?: true

                getPrefs().edit()
                    .putBoolean("DARK_MODE", isDark)
                    .putInt("SNOOZE_COUNT", snoozeCount)
                    .putInt("SNOOZE_MINUTES", snoozeMin)
                    .putInt("MISSION_TIMEOUT_MIN", timeoutMin)
                    .putInt("BACKUP_AFTER_MIN", backupMin)
                    .putBoolean("GRADUAL_VOLUME", gradualVol)
                    .apply()

                if (isDark) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                }
            }
        } catch (e: Exception) {
            Log.w("SettingsRepository", "Cloud settings sync failed: ${e.message}", e)
        }
    }
}
