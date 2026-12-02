package com.example.wakequest.data

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class SyncRepository(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun getAlarmDao(): AlarmDao {
        val uid = auth.currentUser?.uid
        return AppDatabase.getDatabase(context, uid).alarmDao()
    }

    suspend fun getAllAlarms(): List<Alarm> {
        val user = auth.currentUser
        if (user != null) {
            // Merge guest alarms to cloud user account on first sync if any guest alarms exist
            mergeGuestAlarmsIfAny(user.uid)

            // Trigger background cloud sync non-blocking
            syncFromCloud(user.uid)
        }
        return getAlarmDao().getAllAlarm()
    }

    suspend fun addAlarm(alarm: Alarm) {
        getAlarmDao().addAlarm(alarm)
        syncToCloud(alarm)
    }

    suspend fun updateAlarm(alarm: Alarm) {
        getAlarmDao().updateAlarm(alarm)
        syncToCloud(alarm)
    }

    suspend fun deleteAlarm(alarm: Alarm) {
        getAlarmDao().deleteAlarm(alarm)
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
                Log.w("SyncRepository", "Cloud delete failed: ${e.message}", e)
            }
        }
    }

    private suspend fun syncToCloud(alarm: Alarm) {
        val user = auth.currentUser ?: return
        try {
            val dto = AlarmDto.fromAlarm(alarm)
            firestore.collection("users")
                .document(user.uid)
                .collection("alarms")
                .document(alarm.alarmId.toString())
                .set(dto)
                .await()
        } catch (e: Exception) {
            Log.w("SyncRepository", "Cloud upload failed: ${e.message}", e)
        }
    }

    private suspend fun syncFromCloud(uid: String) {
        try {
            val snapshot = firestore.collection("users")
                .document(uid)
                .collection("alarms")
                .get()
                .await()

            val dtos = snapshot.toObjects(AlarmDto::class.java)
            val dao = getAlarmDao()
            dtos.forEach { dto ->
                dao.addAlarm(dto.toAlarm(localId = dto.docId.toIntOrNull() ?: 0))
            }
        } catch (e: Exception) {
            Log.w("SyncRepository", "Cloud download failed: ${e.message}", e)
        }
    }

    private suspend fun mergeGuestAlarmsIfAny(uid: String) {
        try {
            val guestDao = AppDatabase.getDatabase(context, null).alarmDao()
            val guestAlarms = guestDao.getAllAlarm()
            if (guestAlarms.isNotEmpty()) {
                val userDatabase = AppDatabase.getDatabase(context, uid)
                guestAlarms.forEach { alarm ->
                    userDatabase.alarmDao().addAlarm(alarm)
                    syncToCloud(alarm)
                    guestDao.deleteAlarm(alarm) // Clear guest DB after merging
                }
            }
        } catch (e: Exception) {
            Log.w("SyncRepository", "Guest alarm merge failed: ${e.message}", e)
        }
    }
}
