package com.example.wakequest.data

import android.content.Context
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class SettingsRepository(private val context: Context) {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun getSharedPreferences() {
        val uid = auth.currentUser?.uid
        val prefName = if (uid.isNullOrEmpty()) "wakequest_prefs" else "wakequest_prefs_$uid"
        context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
    }

    fun isDarkModeEnabled(): Boolean {
        val uid = auth.currentUser?.uid
        val prefName = if (uid.isNullOrEmpty()) "wakequest_prefs" else "wakequest_prefs_$uid"
        return context.getSharedPreferences(prefName, Context.MODE_PRIVATE).getBoolean("DARK_MODE", false)
    }

    suspend fun setDarkModeEnabled(enabled: Boolean) {
        val uid = auth.currentUser?.uid
        val prefName = if (uid.isNullOrEmpty()) "wakequest_prefs" else "wakequest_prefs_$uid"
        context.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().putBoolean("DARK_MODE", enabled).apply()

        if (enabled) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        if (uid != null) {
            try {
                val data = mapOf("DARK_MODE" to enabled)
                firestore.collection("users").document(uid).collection("settings").document("main").set(data).await()
            } catch (e: Exception) {
                Log.w("SettingsRepository", "Cloud settings update failed: ${e.message}", e)
            }
        }
    }

    suspend fun syncCloudSettings() {
        val uid = auth.currentUser?.uid ?: return
        try {
            val doc = firestore.collection("users").document(uid).collection("settings").document("main").get().await()
            if (doc.exists()) {
                val isDark = doc.getBoolean("DARK_MODE") ?: false
                val prefName = "wakequest_prefs_$uid"
                context.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().putBoolean("DARK_MODE", isDark).apply()
                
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
