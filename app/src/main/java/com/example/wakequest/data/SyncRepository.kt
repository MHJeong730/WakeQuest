package com.example.wakequest.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class SyncRepository(context: Context) {

    private val alarmDao = AppDatabase.getDatabase(context).alarmDao()
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    suspend fun getAllAlarms(): List<Alarm> {
        val user = auth.currentUser
        if (user != null) {
            try {
                val snapshot = firestore.collection("users")
                    .document(user.uid)
                    .collection("alarms")
                    .get()
                    .await()
                
                val cloudAlarms = snapshot.toObjects(Alarm::class.java)
                cloudAlarms.forEach { alarm ->
                    alarmDao.addAlarm(alarm)
                }
            } catch (e: Exception) {
                // Ignore sync error and fallback to local
            }
        }
        return alarmDao.getAllAlarm()
    }

    suspend fun updateAlarm(alarm: Alarm) {
        alarmDao.updateAlarm(alarm)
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