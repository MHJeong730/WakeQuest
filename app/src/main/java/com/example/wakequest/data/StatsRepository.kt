package com.example.wakequest.data

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class StatsRepository(private val context: Context) {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun getRecordDao(): WakeRecordDao {
        val uid = auth.currentUser?.uid
        return AppDatabase.getDatabase(context, uid).wakeRecordDao()
    }

    suspend fun recordWakeup(missionType: String, isSuccess: Boolean = true, snoozeCount: Int = 0) {
        val record = WakeRecord(
            wakeTimeMillis = System.currentTimeMillis(),
            missionType = missionType,
            isSuccess = isSuccess,
            snoozeCount = snoozeCount
        )
        getRecordDao().addRecord(record)

        val user = auth.currentUser
        if (user != null) {
            try {
                firestore.collection("users")
                    .document(user.uid)
                    .collection("records")
                    .document(record.wakeTimeMillis.toString())
                    .set(record)
                    .await()
            } catch (e: Exception) {
                Log.w("StatsRepository", "Cloud record sync failed: ${e.message}", e)
            }
        }
    }

    suspend fun getStatsSummary(): StatsSummary {
        val user = auth.currentUser
        if (user != null) {
            try {
                val snapshot = firestore.collection("users")
                    .document(user.uid)
                    .collection("records")
                    .get()
                    .await()

                val cloudRecords = snapshot.toObjects(WakeRecord::class.java)
                val dao = getRecordDao()
                cloudRecords.forEach { record ->
                    dao.addRecord(record)
                }
            } catch (e: Exception) {
                Log.w("StatsRepository", "Cloud records download failed: ${e.message}", e)
            }
        }

        val records = getRecordDao().getAllRecords()
        return calculateStats(records)
    }

    private fun calculateStats(records: List<WakeRecord>): StatsSummary {
        if (records.isEmpty()) {
            return StatsSummary(
                streakCount = 0,
                totalWakeups = 0,
                favoriteMission = "None",
                avgTime = "N/A",
                snoozeRate = "0%"
            )
        }

        val totalWakeups = records.count { it.isSuccess }
        val favMission = records.groupBy { it.missionType }
            .maxByOrNull { it.value.size }?.key ?: "Shake"

        val totalSnoozes = records.sumOf { it.snoozeCount }
        val snoozeRatePercent = if (records.isNotEmpty()) (totalSnoozes.toFloat() / records.size * 100).toInt() else 0

        return StatsSummary(
            streakCount = totalWakeups, // Simple calculation for prototype
            totalWakeups = totalWakeups,
            favoriteMission = favMission,
            avgTime = "07:00 AM",
            snoozeRate = "$snoozeRatePercent%"
        )
    }
}

data class StatsSummary(
    val streakCount: Int,
    val totalWakeups: Int,
    val favoriteMission: String,
    val avgTime: String,
    val snoozeRate: String
)
