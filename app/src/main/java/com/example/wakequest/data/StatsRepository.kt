package com.example.wakequest.data

import android.content.Context
import android.util.Log
import com.example.wakequest.AlarmScheduler
import com.example.wakequest.AppScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZonedDateTime
import java.util.Collections

/**
 * 기상 기록 저장 + 스탯 계산.
 * Firestore에는 Map으로 올리고 필드를 직접 읽는다. WakeRecord는 val 속성이라
 * toObjects(WakeRecord::class.java)로는 값이 채워지지 않는다 (§3 ERR-41).
 */
class StatsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private fun recordDao(uid: String?): WakeRecordDao = AppDatabase.getDatabase(appContext, uid).wakeRecordDao()

    private fun recordsCollection(uid: String): CollectionReference =
        firestore.collection("users").document(uid).collection("records")

    /** ownerKey를 주면 그 소유자의 DB에 저장한다 (울림 서비스용). 없으면 현재 로그인 계정/게스트. */
    suspend fun recordWakeup(
        missionType: String,
        isSuccess: Boolean,
        snoozeCount: Int,
        alarmSyncId: String,
        ownerKey: String? = null,
        missionDurationMs: Long = 0L
    ) {
        val ownerUid = if (ownerKey != null) AlarmScheduler.ownerUid(ownerKey) else auth.currentUser?.uid
        val record = WakeRecord(
            wakeTimeMillis = System.currentTimeMillis(),
            alarmSyncId = alarmSyncId,
            missionType = missionType,
            isSuccess = isSuccess,
            snoozeCount = snoozeCount,
            missionDurationMs = missionDurationMs
        )
        recordDao(ownerUid).addRecord(record)
        Log.d(TAG, "Recorded wake-up: $missionType success=$isSuccess snooze=$snoozeCount time=${missionDurationMs}ms")

        if (ownerUid == null || ownerUid != auth.currentUser?.uid) return
        try {
            withTimeoutOrNull(AppScope.CLOUD_TIMEOUT_MS) {
                recordsCollection(ownerUid).document(record.wakeTimeMillis.toString()).set(toMap(record)).await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cloud record sync failed: ${e.message}", e)
        }
    }

    /** 클라우드 기록은 앱 실행 중 계정마다 한 번만 내려받는다 (화면을 열 때마다 받지 않음). */
    suspend fun getStatsSummary(): StatsSnapshot {
        val uid = auth.currentUser?.uid
        if (uid != null && fetchedOwners.add(uid)) downloadRecords(uid)
        return StatsCalculator.calculate(recordDao(uid).getAllRecords(), ZonedDateTime.now())
    }

    /** 동기화 없이 로컬 기록만 읽는다 (성공 화면용). */
    suspend fun getLocalRecords(ownerUid: String?): List<WakeRecord> = recordDao(ownerUid).getAllRecords()

    private suspend fun downloadRecords(uid: String) {
        try {
            val snapshot = withTimeoutOrNull(SYNC_TIMEOUT_MS) { recordsCollection(uid).get().await() }
            if (snapshot == null) {
                fetchedOwners.remove(uid)   // 다음에 다시 시도
                return
            }
            val dao = recordDao(uid)
            // wakeTimeMillis 고유 인덱스 + REPLACE라 같은 기록이 두 번 들어가지 않는다.
            snapshot.documents.mapNotNull { fromDocument(it) }.forEach { dao.addRecord(it) }
        } catch (e: Exception) {
            fetchedOwners.remove(uid)
            Log.w(TAG, "Cloud records download failed: ${e.message}", e)
        }
    }

    private fun toMap(record: WakeRecord): Map<String, Any> = mapOf(
        "wakeTimeMillis" to record.wakeTimeMillis,
        "alarmSyncId" to record.alarmSyncId,
        "missionType" to record.missionType,
        "isSuccess" to record.isSuccess,
        "snoozeCount" to record.snoozeCount,
        "missionDurationMs" to record.missionDurationMs
    )

    /** v3가 올린 문서는 isSuccess가 "success" 필드로 저장되어 있어 둘 다 읽는다. */
    private fun fromDocument(doc: DocumentSnapshot): WakeRecord? {
        val time = doc.getLong("wakeTimeMillis") ?: doc.id.toLongOrNull() ?: return null
        return WakeRecord(
            wakeTimeMillis = time,
            alarmSyncId = doc.getString("alarmSyncId").orEmpty(),
            missionType = doc.getString("missionType") ?: "SHAKE",
            isSuccess = doc.getBoolean("isSuccess") ?: doc.getBoolean("success") ?: true,
            snoozeCount = doc.getLong("snoozeCount")?.toInt() ?: 0,
            missionDurationMs = doc.getLong("missionDurationMs") ?: 0L
        )
    }

    companion object {
        private const val TAG = "StatsRepository"
        private const val SYNC_TIMEOUT_MS = 10_000L
        private val fetchedOwners: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    }
}
