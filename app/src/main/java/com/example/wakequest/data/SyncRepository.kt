package com.example.wakequest.data

import android.content.Context
import android.util.Log
import com.example.wakequest.AlarmScheduler
import com.example.wakequest.AppScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 알람의 로컬(Room) 저장과 Firestore 동기화.
 * 클라우드 문서 ID는 항상 Alarm.syncId(UUID)다. 로컬 alarmId는 기기마다 다르므로 문서 ID로 쓰지 않는다.
 */
class SyncRepository(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun currentUid(): String? = auth.currentUser?.uid

    private fun alarmDao(uid: String?): AlarmDao = AppDatabase.getDatabase(context, uid).alarmDao()

    private fun alarmsCollection(uid: String): CollectionReference =
        firestore.collection("users").document(uid).collection("alarms")

    /** 목록 화면용. 로그인 상태면 게스트 병합 → 클라우드 반영 → 로컬 중복 정리를 한 뒤 로컬 목록을 돌려준다. */
    suspend fun getAllAlarms(): List<Alarm> {
        val uid = currentUid()
        if (uid != null) {
            // 화면이 빠르게 여러 번 resume되어 동기화가 겹치면 같은 알람이 두 번 삽입될 수 있으므로 한 번에 하나만 실행한다.
            syncMutex.withLock {
                mergeGuestAlarmsIfAny(uid)
                syncFromCloud(uid)
                removeLocalDuplicates(uid)
            }
        }
        return alarmDao(uid).getAllAlarm()
    }

    /** 동기화 없이 로컬에서 한 건만 읽는다 (수정 화면, 토글용). */
    suspend fun getLocalAlarm(alarmId: Int): Alarm? = alarmDao(currentUid()).getAlarmById(alarmId)

    /** 새 알람 저장. 실제 alarmId가 들어간 객체를 돌려주므로 호출자는 반드시 이 객체로 예약한다. */
    suspend fun addAlarm(alarm: Alarm): Alarm {
        val newId = alarmDao(currentUid()).addAlarm(alarm.copy(alarmId = 0))
        val saved = alarm.copy(alarmId = newId.toInt())
        uploadAlarm(saved)
        return saved
    }

    suspend fun updateAlarm(alarm: Alarm) {
        alarmDao(currentUid()).updateAlarm(alarm)
        uploadAlarm(alarm)
    }

    suspend fun deleteAlarm(alarm: Alarm) {
        val uid = currentUid()
        alarmDao(uid).deleteAlarm(alarm)
        RingtoneCache.deleteFor(context, alarm)
        if (uid == null) return
        try {
            withTimeoutOrNull(AppScope.CLOUD_TIMEOUT_MS) {
                alarmsCollection(uid).document(alarm.syncId).delete().await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cloud delete failed: ${e.message}", e)
        }
    }

    /** 현재 로그인 계정의 클라우드에 알람 한 건을 올린다. 게스트면 아무 일도 하지 않는다. */
    suspend fun uploadAlarm(alarm: Alarm) {
        val uid = currentUid() ?: return
        try {
            withTimeoutOrNull(AppScope.CLOUD_TIMEOUT_MS) {
                alarmsCollection(uid).document(alarm.syncId).set(AlarmDto.fromAlarm(alarm)).await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cloud upload failed: ${e.message}", e)
        }
    }

    private suspend fun syncFromCloud(uid: String) {
        val snapshot = try {
            withTimeoutOrNull(SYNC_TIMEOUT_MS) { alarmsCollection(uid).get().await() }
        } catch (e: Exception) {
            Log.w(TAG, "Cloud download failed: ${e.message}", e)
            null
        }
        if (snapshot == null) return

        // (문서 ID, syncId 키, DTO). 예전 코드가 만든 숫자 ID 문서("0", "5" …)도 docId 필드에는 syncId가 들어 있다.
        val entries = snapshot.documents.mapNotNull { doc ->
            val dto = doc.toObject(AlarmDto::class.java) ?: return@mapNotNull null
            Triple(doc.id, dto.docId.ifBlank { doc.id }, dto)
        }
        val dao = alarmDao(uid)
        for ((key, group) in entries.groupBy { it.second }) {
            val newest = group.maxBy { it.third.updatedAt }.third.copy(docId = key)
            val legacyDocIds = group.map { it.first }.filter { it != key }
            if (legacyDocIds.isNotEmpty()) {
                val canonical = group.firstOrNull { it.first == key }?.third
                migrateLegacyDocuments(uid, key, newest, canonical, legacyDocIds)
            }
            upsertLocal(dao, newest.toAlarm())
        }
    }

    /** 숫자 ID 문서를 syncId 문서로 옮기고 지운다. */
    private suspend fun migrateLegacyDocuments(
        uid: String,
        key: String,
        newest: AlarmDto,
        canonical: AlarmDto?,
        legacyDocIds: List<String>
    ) {
        try {
            withTimeoutOrNull(AppScope.CLOUD_TIMEOUT_MS) {
                if (canonical == null || canonical.updatedAt < newest.updatedAt) {
                    alarmsCollection(uid).document(key).set(newest).await()
                }
                legacyDocIds.forEach { alarmsCollection(uid).document(it).delete().await() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Legacy alarm document migration failed: ${e.message}", e)
        }
    }

    /** syncId로 로컬 행을 찾아 있으면 갱신(로컬 alarmId·링톤 캐시 유지), 없으면 새로 넣는다. */
    private suspend fun upsertLocal(dao: AlarmDao, cloud: Alarm) {
        val local = dao.getAlarmBySyncId(cloud.syncId)
        if (local == null) {
            dao.addAlarm(cloud.copy(alarmId = 0))
            return
        }
        val keepPath = if (local.ringtoneUrl == cloud.ringtoneUrl) {
            local.ringtoneLocalPath
        } else {
            RingtoneCache.deleteFile(local.ringtoneLocalPath)
            null
        }
        val merged = cloud.copy(alarmId = local.alarmId, ringtoneLocalPath = keepPath)
        if (merged != local) dao.updateAlarm(merged)
    }

    /** 예전 버그로 생긴 같은 syncId의 중복 행을 지운다. 가장 작은 alarmId 하나만 남기고, 지우기 전에 예약도 취소한다. */
    private suspend fun removeLocalDuplicates(uid: String) {
        val dao = alarmDao(uid)
        val scheduler = AlarmScheduler(context)
        dao.getAllAlarm()
            .groupBy { it.syncId }
            .values
            .filter { it.size > 1 }
            .forEach { duplicates ->
                duplicates.sortedBy { it.alarmId }.drop(1).forEach { duplicate ->
                    scheduler.cancel(duplicate, uid)
                    dao.deleteAlarm(duplicate)
                    Log.d(TAG, "Removed duplicate alarm row ${duplicate.alarmId}")
                }
            }
    }

    /** 게스트로 만든 알람을 첫 로그인 계정으로 옮긴다. 게스트 예약은 먼저 취소한다. */
    private suspend fun mergeGuestAlarmsIfAny(uid: String) {
        try {
            val guestDao = alarmDao(null)
            val guestAlarms = guestDao.getAllAlarm()
            if (guestAlarms.isEmpty()) return
            val userDao = alarmDao(uid)
            val scheduler = AlarmScheduler(context)
            guestAlarms.forEach { guest ->
                scheduler.cancel(guest, null)
                if (userDao.getAlarmBySyncId(guest.syncId) == null) {
                    val newId = userDao.addAlarm(guest.copy(alarmId = 0))
                    uploadAlarm(guest.copy(alarmId = newId.toInt()))
                }
                guestDao.deleteAlarm(guest)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Guest alarm merge failed: ${e.message}", e)
        }
    }

    companion object {
        private const val TAG = "SyncRepository"
        private const val SYNC_TIMEOUT_MS = 10_000L
        private val syncMutex = Mutex()
    }
}
