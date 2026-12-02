package com.example.wakequest.data

import android.content.Context
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await

class SyncRepository(context: Context) {

    private val alarmDao = AppDatabase.getDatabase(context).alarmDao()
    private val firestore = Firebase.firestore
    private val auth = Firebase.auth

    suspend fun getAllAlarms(): List<Alarm> {
        val user = auth.currentUser
        if (user != null) {
            try {
                val snapshot = firestore.collection("users")
                    .document(user.uid)
                    .collection("alarms")
                    .get()
                    .await()
                
                // Merge cloud to local (simplistic approach for now)
                val cloudAlarms = snapshot.toObjects(Alarm::class.java)
                cloudAlarms.forEach { alarm ->
                    // Just insert ignoring conflict for simple sync prototype, or update
                    alarmDao.addAlarm(alarm)
                }
            } catch (e: Exception) {
                // Ignore sync error and fallback to local
            }
        }
        return alarmDao.getAllAlarm()
    }

    suspend fun addAlarm(alarm: Alarm) {
        alarmDao.addAlarm(alarm)
        syncToCloud(alarm)
    }

    suspend fun updateAlarm(alarm: Alarm) {
        alarmDao.updateAlarm(alarm)
        syncToCloud(alarm)
    }

    suspend fun deleteAlarm(alarm: Alarm) {
        alarmDao.deleteAlarm(alarm)
        val user = auth.currentUser
        if (user != null) {
            try {
                firestore.collection("users")
                    .document(user.uid)
                    .collection("alarms")
                    .document(alarm.alarmId.toString())
                    .delete()
                    .await()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private suspend fun syncToCloud(alarm: Alarm) {
        val user = auth.currentUser
        if (user != null) {
            try {
                firestore.collection("users")
                    .document(user.uid)
                    .collection("alarms")
                    .document(alarm.alarmId.toString())
                    .set(alarm)
                    .await()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }
}